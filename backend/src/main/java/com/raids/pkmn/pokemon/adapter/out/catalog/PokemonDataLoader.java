package com.raids.pkmn.pokemon.adapter.out.catalog;

import java.io.IOException;
import java.io.InputStream;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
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
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import com.fasterxml.jackson.annotation.JsonProperty;

import com.raids.pkmn.pokemon.domain.Pokemon;
import com.raids.pkmn.pokemon.domain.PokemonSprites;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.net.http.HttpClient;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Carga el catálogo de Pokémon al arrancar la aplicación desde el snapshot empaquetado
 * ({@code pokemon.data.resource}) y lo refresca de forma asíncrona desde la PokeAPI después
 * del arranque (change speed-up-pokemon-catalog-loading).
 * <p>
 * El refresco obtiene el Pokédex completo del endpoint {@code /pokemon} de forma paginada,
 * reconstruye el mapa id→tipos invirtiendo los endpoints {@code /type/*} y deriva las URLs
 * de los sprites determinísticamente a partir del identificador; catálogo y tipos se
 * reemplazan como una sola unidad cuando el ciclo completo tiene éxito y, al fallar, se
 * conserva el estado anterior (change refresh-pokemon-types-from-pokeapi).
 */
@Component
public class PokemonDataLoader {

    private static final Logger log = LoggerFactory.getLogger(PokemonDataLoader.class);

    private static final String SPRITES_BASE_URL =
            "https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/other/official-artwork/";
    private static final Pattern POKEMON_URL_ID = Pattern.compile("/pokemon/(\\d+)/?$");

    /** Tamaño de página fijo del listado de tipos (design D4: los 21 tipos actuales caben). */
    private static final int TYPE_PAGE_SIZE = 100;

    private final RestClient restClient;
    private final ResourceLoader resourceLoader;
    private final ObjectMapper objectMapper;
    private final String resourceLocation;
    private final String typesResourceLocation;
    private final int pageSize;
    private final boolean refreshEnabled;
    private final int maxAttempts;
    private final Duration initialBackoff;

    /** Catálogo en memoria; {@code volatile} para que el refresco asíncrono lo reemplace de forma atómica. */
    private volatile List<Pokemon> pokemons;
    /**
     * Mapa id→tipos; {@code volatile} por la misma razón que {@code pokemons}: se carga
     * desde el recurso empaquetado en el arranque ({@link #load()}) y el refresco lo
     * reemplaza junto con el catálogo cuando el ciclo completo tiene éxito.
     */
    private volatile Map<Long, List<String>> typesById = Map.of();

    /**
     * Guarda anti-solapamiento (change periodic-pokemon-catalog-refresh): el refresco
     * inicial (thread virtual del arranque) y el periódico (job) comparten esta guarda;
     * si ya hay un refresco en curso, la invocación solapada se descarta.
     */
    private final AtomicBoolean refreshInProgress = new AtomicBoolean(false);

    @Autowired
    public PokemonDataLoader(ResourceLoader resourceLoader,
                             ObjectMapper objectMapper,
                             PokemonProperties properties) {
        this(resourceLoader, objectMapper, properties,
                buildRestClient(properties.api().baseUrl(), properties.api().connectTimeout(),
                        properties.api().readTimeout()));
    }

    /**
     * Constructor para tests: permite inyectar un {@link RestClient} ya construido
     * (por ejemplo, enlazado a un MockRestServiceServer). Público para los tests del
     * feature fuera de este paquete (p. ej. el job de refresco periódico).
     */
    public PokemonDataLoader(ResourceLoader resourceLoader, ObjectMapper objectMapper, PokemonProperties properties,
                      RestClient restClient) {
        this.resourceLoader = resourceLoader;
        this.objectMapper = objectMapper;
        this.resourceLocation = properties.data().resource();
        this.typesResourceLocation = properties.data().typesResource();
        this.pageSize = properties.api().pageSize();
        this.refreshEnabled = properties.api().refreshEnabled();
        this.maxAttempts = Math.max(1, properties.api().maxAttempts());
        this.initialBackoff = properties.api().initialBackoff();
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
    public void load() {
        this.typesById = loadTypesById();
        this.pokemons = loadSnapshot();
        log.info("Catálogo de Pokémon cargado desde el snapshot empaquetado: {} registros", this.pokemons.size());
    }

    /**
     * Catálogo de Pokémon en memoria. Invariante: no es {@code null} tras {@link #load()}
     * (@PostConstruct); el refresco asíncrono lo reemplaza de forma atómica cuando la
     * PokeAPI responde.
     */
    public List<Pokemon> getPokemons() {
        return pokemons;
    }

    /**
     * Refresca el catálogo desde la PokeAPI con reintentos y backoff exponencial
     * (change periodic-pokemon-catalog-refresh): al éxito reemplaza de forma atómica el
     * catálogo y el mapa de tipos como una sola unidad;
     * si se agotan los intentos conserva el último catálogo válido (snapshot empaquetado
     * o refresco anterior) y loguea un warning. La espera entre intentos es
     * interrumpible: si el hilo es interrumpido se restaura su flag y se conserva el
     * catálogo anterior. Una invocación solapada (mientras hay un refresco en curso) se
     * descarta sin llegar a HTTP.
     */
    public void refreshFromPokeApi() {
        if (!refreshInProgress.compareAndSet(false, true)) {
            log.debug("Refresco del catálogo ya en curso; se descarta la invocación solapada");
            return;
        }
        try {
            refreshWithRetries();
        } finally {
            refreshInProgress.set(false);
        }
    }

    private void refreshWithRetries() {
        Duration backoff = initialBackoff;
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                // Todo o nada por ciclo (design D2): el listado y la inversión de /type se
                // construyen en variables locales y ambos campos volatile se asignan juntos
                // solo al completar el ciclo; cualquier fallo conserva el estado anterior.
                List<PokeApiRef> refs = fetchPokemonRefs();
                Map<Long, List<String>> fetchedTypes = fetchTypesFromPokeApi();
                List<Pokemon> fetched = refs.stream()
                        .map(ref -> toPokemonInfo(ref, fetchedTypes))
                        .toList();
                this.typesById = fetchedTypes;
                this.pokemons = fetched;
                log.info("Catálogo de Pokémon refrescado desde PokeAPI: {} registros, {} ids con tipos",
                        fetched.size(), fetchedTypes.size());
                return;
            } catch (RuntimeException e) {
                if (attempt == maxAttempts) {
                    log.warn("No se pudo refrescar el catálogo desde PokeAPI tras {} intentos ({}); "
                            + "se conserva el catálogo anterior", maxAttempts, e.getMessage());
                    return;
                }
                log.warn("Fallo al refrescar el catálogo desde PokeAPI (intento {}/{}): {}; "
                        + "se reintenta en {} ms", attempt, maxAttempts, e.getMessage(), backoff.toMillis());
                if (!sleepInterruptibly(backoff)) {
                    log.warn("Refresco del catálogo interrumpido; se conserva el catálogo anterior");
                    return;
                }
                backoff = backoff.multipliedBy(2);
            }
        }
    }

    /** Espera interrumpible entre intentos de refresco; {@code false} si el hilo fue interrumpido. */
    private static boolean sleepInterruptibly(Duration backoff) {
        try {
            Thread.sleep(backoff);
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    /**
     * Dispara el refresco asíncrono después del arranque: la app sirve el snapshot de
     * inmediato y la PokeAPI actualiza el catálogo en un thread virtual dedicado, fuera
     * del camino crítico (design D2). Se desactiva con
     * {@code pokemon.api.refresh-enabled=false} (hermeticidad de tests).
     */
    @EventListener(ApplicationReadyEvent.class)
    void refreshAfterStartup() {
        if (!refreshEnabled) {
            return;
        }
        // Thread virtual (change harden-backend-robustness): el refresco hace llamadas
        // HTTP bloqueantes a la PokeAPI; los threads virtuales no ocupan threads de
        // plataforma mientras esperan E/S. Son daemon por naturaleza.
        Thread.ofVirtual().name("pokemon-catalog-refresh").start(this::refreshFromPokeApi);
    }

    /**
     * Obtiene el listado paginado de Pokémon desde {@code /pokemon} (referencias
     * nombre+URL). Un listado vacío se considera fallo del ciclo.
     */
    private List<PokeApiRef> fetchPokemonRefs() {
        List<PokeApiRef> result = new ArrayList<>();
        int offset = 0;
        while (true) {
            PokeApiPage page = restClient.get()
                    .uri("/pokemon?limit={limit}&offset={offset}", pageSize, offset)
                    .retrieve()
                    .body(PokeApiPage.class);
            if (page == null || page.results() == null || page.results().isEmpty()) {
                break;
            }
            result.addAll(page.results());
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

    /**
     * Construye el mapa id→tipos invirtiendo los endpoints de tipos de la PokeAPI
     * (change refresh-pokemon-types-from-pokeapi): lista los tipos ({@code GET /type})
     * y consulta cada uno ({@code GET /type/{name}}) para invertir la pertenencia
     * {@code pokemon[]}, ordenando los tipos de cada Pokémon por su {@code slot}.
     * Un mapa vacío se considera fallo del ciclo (design D3): se lanza
     * {@link IllegalStateException} para que el refresco reintente el ciclo completo.
     * Package-private para el test unitario de la inversión.
     */
    Map<Long, List<String>> fetchTypesFromPokeApi() {
        Map<Long, List<PokeApiTypeSlot>> slotsById = new HashMap<>();
        int offset = 0;
        while (true) {
            PokeApiTypePage page = restClient.get()
                    .uri("/type?limit={limit}&offset={offset}", TYPE_PAGE_SIZE, offset)
                    .retrieve()
                    .body(PokeApiTypePage.class);
            if (page == null || page.results() == null || page.results().isEmpty()) {
                break;
            }
            for (PokeApiRef typeRef : page.results()) {
                PokeApiTypeDetail detail = restClient.get()
                        .uri("/type/{name}", typeRef.name())
                        .retrieve()
                        .body(PokeApiTypeDetail.class);
                if (detail == null || detail.pokemon() == null) {
                    continue;
                }
                for (PokeApiTypeMember member : detail.pokemon()) {
                    Long id = extractId(member.pokemon().url());
                    slotsById.computeIfAbsent(id, key -> new ArrayList<>())
                            .add(new PokeApiTypeSlot(member.slot(), typeRef.name()));
                }
            }
            if (page.next() == null) {
                break;
            }
            offset += page.results().size();
        }
        if (slotsById.isEmpty()) {
            throw new IllegalStateException("La PokeAPI no devolvió tipos de Pokémon");
        }
        Map<Long, List<String>> typesById = new HashMap<>();
        slotsById.forEach((id, slots) -> typesById.put(id, slots.stream()
                .sorted(Comparator.comparingInt(PokeApiTypeSlot::slot))
                .map(PokeApiTypeSlot::typeName)
                .toList()));
        return Map.copyOf(typesById);
    }

    private Pokemon toPokemonInfo(PokeApiRef ref, Map<Long, List<String>> typesById) {
        Long id = extractId(ref.url());
        String frontDefault = SPRITES_BASE_URL + id + ".png";
        String frontShiny = SPRITES_BASE_URL + "shiny/" + id + ".png";
        List<String> types = typesById.getOrDefault(id, List.of());
        return new Pokemon(id, ref.name(), types, frontDefault, new PokemonSprites(frontDefault, frontShiny));
    }

    /**
     * Carga el mapeo estático id→tipos empaquetado. Si el recurso no está disponible,
     * se usa un mapa vacío (los Pokémon quedarían sin tipos, sin fallar el arranque).
     * Las claves no numéricas se descartan individualmente con un warning (change
     * harden-pokemon-types-loading): una clave defectuosa no aborta el arranque ni
     * desecha los tipos del resto.
     */
    private Map<Long, List<String>> loadTypesById() {
        Resource resource = resourceLoader.getResource(typesResourceLocation);
        try (InputStream inputStream = resource.getInputStream()) {
            Map<String, List<String>> raw = objectMapper.readValue(inputStream, new TypeReference<>() {
            });
            Map<Long, List<String>> map = new HashMap<>();
            raw.forEach((key, value) -> {
                try {
                    map.put(Long.valueOf(key), List.copyOf(value));
                } catch (NumberFormatException e) {
                    log.warn("Entrada con clave no numérica '{}' descartada del mapa de tipos {}",
                            key, typesResourceLocation);
                }
            });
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

    private List<Pokemon> loadSnapshot() {
        Resource resource = resourceLoader.getResource(resourceLocation);
        try (InputStream inputStream = resource.getInputStream()) {
            List<SnapshotPokemon> loaded = objectMapper.readValue(inputStream, new TypeReference<>() {
            });
            return loaded.stream().map(this::toPokemon).toList();
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo cargar el snapshot de Pokémon: " + resourceLocation, e);
        }
    }

    private Pokemon toPokemon(SnapshotPokemon snapshot) {
        PokemonSprites sprites = snapshot.sprites() == null
                ? null
                : new PokemonSprites(snapshot.sprites().frontDefault(), snapshot.sprites().frontShiny());
        return new Pokemon(snapshot.id(), snapshot.name(), snapshot.types(), snapshot.spriteUrl(), sprites);
    }

    /** Forma JSON del snapshot empaquetado; se mapea a dominio en {@link #toPokemon}. */
    record SnapshotPokemon(Long id, String name, List<String> types, String spriteUrl, SnapshotSprites sprites) {
    }

    record SnapshotSprites(
            @JsonProperty("front_default") String frontDefault,
            @JsonProperty("front_shiny") String frontShiny) {
    }

    record PokeApiPage(String next, List<PokeApiRef> results) {
    }

    record PokeApiRef(String name, String url) {
    }

    record PokeApiTypePage(String next, List<PokeApiRef> results) {
    }

    /** Detalle de un tipo: pertenencia {@code pokemon[]} con el {@code slot} de cada Pokémon. */
    record PokeApiTypeDetail(List<PokeApiTypeMember> pokemon) {
    }

    record PokeApiTypeMember(PokeApiRef pokemon, int slot) {
    }

    /** Par (slot, nombre de tipo) acumulado en la inversión de {@code /type/*}; se ordena por slot. */
    private record PokeApiTypeSlot(int slot, String typeName) {
    }
}