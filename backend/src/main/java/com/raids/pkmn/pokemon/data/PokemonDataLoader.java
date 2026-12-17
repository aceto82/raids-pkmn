package com.raids.pkmn.pokemon.data;

import java.io.IOException;
import java.io.InputStream;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import jakarta.annotation.PostConstruct;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import com.raids.pkmn.pokemon.model.PokemonInfoRecord;
import com.raids.pkmn.pokemon.model.PokemonSprites;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.net.http.HttpClient;

/**
 * Carga el catálogo de Pokémon al arrancar la aplicación desde el snapshot empaquetado
 * ({@code pokemon.data.resource}) y lo refresca de forma asíncrona desde la PokeAPI después
 * del arranque (change speed-up-pokemon-catalog-loading).
 * <p>
 * El refresco obtiene el Pokédex completo del endpoint {@code /pokemon} de forma paginada y
 * deriva las URLs de los sprites determinísticamente a partir del identificador; al fallar,
 * conserva el snapshot.
 */
@Component
public class PokemonDataLoader {

    private static final Logger log = LoggerFactory.getLogger(PokemonDataLoader.class);

    private static final String SPRITES_BASE_URL =
            "https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/other/official-artwork/";
    private static final Pattern POKEMON_URL_ID = Pattern.compile("/pokemon/(\\d+)/?$");

    private final RestClient restClient;
    private final ResourceLoader resourceLoader;
    private final ObjectMapper objectMapper;
    private final String resourceLocation;
    private final String typesResourceLocation;
    private final int pageSize;
    private final boolean refreshOnStartup;

    /** Catálogo en memoria; {@code volatile} para que el refresco asíncrono lo reemplace de forma atómica. */
    private volatile List<PokemonInfoRecord> pokemons;
    private Map<Long, List<String>> typesById = Map.of();

    @Autowired
    public PokemonDataLoader(ResourceLoader resourceLoader,
                             ObjectMapper objectMapper,
                             @Value("${pokemon.data.resource:classpath:pokemons.json}") String resourceLocation,
                             @Value("${pokemon.data.types-resource:classpath:pokemon-types.json}") String typesResourceLocation,
                             @Value("${pokemon.api.base-url:https://pokeapi.co/api/v2}") String baseUrl,
                             @Value("${pokemon.api.page-size:100}") int pageSize,
                             @Value("${pokemon.api.connect-timeout:2s}") Duration connectTimeout,
                             @Value("${pokemon.api.read-timeout:5s}") Duration readTimeout,
                             @Value("${pokemon.api.refresh-on-startup:true}") boolean refreshOnStartup) {
        this(resourceLoader, objectMapper, resourceLocation, typesResourceLocation, pageSize, refreshOnStartup,
                buildRestClient(baseUrl, connectTimeout, readTimeout));
    }

    /**
     * Constructor para tests: permite inyectar un {@link RestClient} ya construido
     * (por ejemplo, enlazado a un MockRestServiceServer).
     */
    PokemonDataLoader(ResourceLoader resourceLoader, ObjectMapper objectMapper, String resourceLocation,
                      String typesResourceLocation, int pageSize, boolean refreshOnStartup, RestClient restClient) {
        this.resourceLoader = resourceLoader;
        this.objectMapper = objectMapper;
        this.resourceLocation = resourceLocation;
        this.typesResourceLocation = typesResourceLocation;
        this.pageSize = pageSize;
        this.refreshOnStartup = refreshOnStartup;
        this.restClient = restClient;
    }

    private static RestClient buildRestClient(String baseUrl, Duration connectTimeout, Duration readTimeout) {
        JdkClientHttpRequestFactory requestFactory =
                new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(connectTimeout).build());
        requestFactory.setReadTimeout(readTimeout);
        return RestClient.builder().baseUrl(baseUrl).requestFactory(requestFactory).build();
    }

    /**
     * Carga el catálogo al arrancar desde el snapshot empaquetado (lecturas locales, sin red
     * en el camino crítico del arranque). El refresco desde la PokeAPI ocurre después del
     * arranque de forma asíncrona ({@link #refreshAfterStartup()}); el arranque nunca falla
     * por un problema con la API externa.
     */
    @PostConstruct
    void load() {
        this.typesById = loadTypesById();
        this.pokemons = loadSnapshot();
        log.info("Catálogo de Pokémon cargado desde el snapshot empaquetado: {} registros", this.pokemons.size());
    }

    /**
     * Catálogo de Pokémon en memoria. Invariante: no es {@code null} tras {@link #load()}
     * (@PostConstruct); el refresco asíncrono lo reemplaza de forma atómica cuando la
     * PokeAPI responde.
     */
    public List<PokemonInfoRecord> getPokemons() {
        return pokemons;
    }

    /**
     * Refresca el catálogo desde la PokeAPI: al éxito lo reemplaza de forma atómica; al
     * fallar conserva el snapshot y loguea un warning, sin reintentos (el siguiente
     * arranque reintenta).
     */
    void refreshFromPokeApi() {
        try {
            List<PokemonInfoRecord> fetched = fetchFromPokeApi();
            this.pokemons = fetched;
            log.info("Catálogo de Pokémon refrescado desde PokeAPI: {} registros", fetched.size());
        } catch (RuntimeException e) {
            log.warn("No se pudo refrescar el catálogo desde PokeAPI ({}); se conserva el snapshot empaquetado",
                    e.getMessage());
        }
    }

    /**
     * Dispara el refresco asíncrono después del arranque: la app sirve el snapshot de
     * inmediato y la PokeAPI actualiza el catálogo en un hilo daemon dedicado, fuera del
     * camino crítico (design D2). Se desactiva con {@code pokemon.api.refresh-on-startup=false}
     * (hermeticidad de tests).
     */
    @EventListener(ApplicationReadyEvent.class)
    void refreshAfterStartup() {
        if (!refreshOnStartup) {
            return;
        }
        Thread refreshThread = new Thread(this::refreshFromPokeApi, "pokemon-catalog-refresh");
        refreshThread.setDaemon(true);
        refreshThread.start();
    }

    private List<PokemonInfoRecord> fetchFromPokeApi() {
        List<PokemonInfoRecord> result = new ArrayList<>();
        int offset = 0;
        while (true) {
            PokeApiPage page = restClient.get()
                    .uri("/pokemon?limit={limit}&offset={offset}", pageSize, offset)
                    .retrieve()
                    .body(PokeApiPage.class);
            if (page == null || page.results() == null || page.results().isEmpty()) {
                break;
            }
            for (PokeApiRef ref : page.results()) {
                result.add(toPokemonInfo(ref));
            }
            if (page.next() == null) {
                break;
            }
            offset += page.results().size();
        }
        if (result.isEmpty()) {
            throw new IllegalStateException("La PokeAPI devolvió un catálogo vacío");
        }
        return List.copyOf(result);
    }

    private PokemonInfoRecord toPokemonInfo(PokeApiRef ref) {
        Long id = extractId(ref.url());
        String frontDefault = SPRITES_BASE_URL + id + ".png";
        String frontShiny = SPRITES_BASE_URL + "shiny/" + id + ".png";
        List<String> types = this.typesById.getOrDefault(id, List.of());
        return new PokemonInfoRecord(id, ref.name(), types, frontDefault, new PokemonSprites(frontDefault, frontShiny));
    }

    /**
     * Carga el mapeo estático id→tipos empaquetado. Si el recurso no está disponible,
     * se usa un mapa vacío (los Pokémon quedarían sin tipos, sin fallar el arranque).
     */
    private Map<Long, List<String>> loadTypesById() {
        Resource resource = resourceLoader.getResource(typesResourceLocation);
        try (InputStream inputStream = resource.getInputStream()) {
            Map<String, List<String>> raw = objectMapper.readValue(inputStream, new TypeReference<>() {
            });
            Map<Long, List<String>> map = new HashMap<>();
            raw.forEach((key, value) -> map.put(Long.valueOf(key), List.copyOf(value)));
            return Map.copyOf(map);
        } catch (IOException e) {
            log.warn("No se pudo cargar el mapa de tipos {}: {}", typesResourceLocation, e.getMessage());
            return Map.of();
        }
    }

    private static Long extractId(String url) {
        Matcher matcher = POKEMON_URL_ID.matcher(url);
        if (!matcher.find()) {
            throw new IllegalStateException("URL de Pokémon inesperada en la PokeAPI: " + url);
        }
        return Long.valueOf(matcher.group(1));
    }

    private List<PokemonInfoRecord> loadSnapshot() {
        Resource resource = resourceLoader.getResource(resourceLocation);
        try (InputStream inputStream = resource.getInputStream()) {
            List<PokemonInfoRecord> loaded = objectMapper.readValue(inputStream, new TypeReference<>() {
            });
            return List.copyOf(loaded);
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo cargar el snapshot de Pokémon: " + resourceLocation, e);
        }
    }

    record PokeApiPage(String next, List<PokeApiRef> results) {
    }

    record PokeApiRef(String name, String url) {
    }
}