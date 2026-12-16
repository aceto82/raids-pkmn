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
 * Carga el catálogo de Pokémon desde la PokeAPI al arrancar la aplicación.
 * <p>
 * Obtiene el Pokédex completo del endpoint {@code /pokemon} de forma paginada y deriva las URLs
 * de los sprites determinísticamente a partir del identificador. Si la PokeAPI no responde,
 * carga un snapshot JSON empaquetado como fallback ({@code pokemon.data.resource}).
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

    private List<PokemonInfoRecord> pokemons;
    private Map<Long, List<String>> typesById = Map.of();

    @Autowired
    public PokemonDataLoader(ResourceLoader resourceLoader,
                             ObjectMapper objectMapper,
                             @Value("${pokemon.data.resource:classpath:pokemons.json}") String resourceLocation,
                             @Value("${pokemon.data.types-resource:classpath:pokemon-types.json}") String typesResourceLocation,
                             @Value("${pokemon.api.base-url:https://pokeapi.co/api/v2}") String baseUrl,
                             @Value("${pokemon.api.page-size:100}") int pageSize,
                             @Value("${pokemon.api.connect-timeout:2s}") Duration connectTimeout,
                             @Value("${pokemon.api.read-timeout:5s}") Duration readTimeout) {
        this(resourceLoader, objectMapper, resourceLocation, typesResourceLocation, pageSize,
                buildRestClient(baseUrl, connectTimeout, readTimeout));
    }

    /**
     * Constructor para tests: permite inyectar un {@link RestClient} ya construido
     * (por ejemplo, enlazado a un MockRestServiceServer).
     */
    PokemonDataLoader(ResourceLoader resourceLoader, ObjectMapper objectMapper, String resourceLocation,
                      String typesResourceLocation, int pageSize, RestClient restClient) {
        this.resourceLoader = resourceLoader;
        this.objectMapper = objectMapper;
        this.resourceLocation = resourceLocation;
        this.typesResourceLocation = typesResourceLocation;
        this.pageSize = pageSize;
        this.restClient = restClient;
    }

    private static RestClient buildRestClient(String baseUrl, Duration connectTimeout, Duration readTimeout) {
        JdkClientHttpRequestFactory requestFactory =
                new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(connectTimeout).build());
        requestFactory.setReadTimeout(readTimeout);
        return RestClient.builder().baseUrl(baseUrl).requestFactory(requestFactory).build();
    }

    /**
     * Carga el catálogo al arrancar: primero desde la PokeAPI y, si falla, desde el snapshot
     * empaquetado. El arranque nunca falla por un problema con la API externa.
     */
    @PostConstruct
    void load() {
        this.typesById = loadTypesById();
        try {
            this.pokemons = fetchFromPokeApi();
            log.info("Catálogo de Pokémon cargado desde PokeAPI: {} registros", this.pokemons.size());
        } catch (RuntimeException e) {
            log.warn("No se pudo cargar el catálogo desde PokeAPI ({}); usando snapshot empaquetado {}",
                    resourceLocation, e.getMessage());
            this.pokemons = loadSnapshot();
        }
    }

    public List<PokemonInfoRecord> getPokemons() {
        if (pokemons == null) {
            load();
        }
        return pokemons;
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