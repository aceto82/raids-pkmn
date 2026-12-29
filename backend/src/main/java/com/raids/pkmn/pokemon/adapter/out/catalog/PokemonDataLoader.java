package com.raids.pkmn.pokemon.adapter.out.catalog;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import jakarta.annotation.PostConstruct;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.raids.pkmn.pokemon.domain.Pokemon;
import com.raids.pkmn.pokemon.domain.PokemonSprites;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

/**
 * Dueño del catálogo de Pokémon en memoria (change extract-pokeapi-client): carga el
 * snapshot empaquetado ({@code pokemon.data.resource}) al arrancar —lecturas locales, sin
 * red en el camino crítico— y reemplaza el catálogo de forma atómica cuando el refresco
 * desde la PokeAPI tiene éxito (change speed-up-pokemon-catalog-loading).
 * <p>
 * El acceso HTTP, la inversión de tipos y los reintentos con backoff los concentra
 * {@link PokeApiClient}; aquí quedan la guarda anti-solapamiento, el swap atómico y los
 * disparadores del refresco (arranque y job periódico). Ante un fallo del cliente, el
 * catálogo anterior (snapshot o refresco previo) se conserva intacto.
 */
@Component
public class PokemonDataLoader {

    private static final Logger log = LoggerFactory.getLogger(PokemonDataLoader.class);

    private final ResourceLoader resourceLoader;
    private final ObjectMapper objectMapper;
    private final String resourceLocation;
    private final PokeApiClient pokeApiClient;
    private final boolean refreshEnabled;

    /**
     * Catálogo en memoria; {@code volatile} para que el refresco asíncrono lo reemplace de
     * forma atómica. Cada {@link Pokemon} lleva sus tipos, así que no se necesita un mapa
     * id→tipos aparte: el refresco los reconstruye desde la PokeAPI en el mismo ciclo.
     */
    private volatile List<Pokemon> pokemons;

    /**
     * Guarda anti-solapamiento (change periodic-pokemon-catalog-refresh): el refresco
     * inicial (thread virtual del arranque), el job periódico y una invocación manual
     * comparten esta guarda; si ya hay un refresco en curso, la invocación solapada se
     * descarta sin llegar al cliente.
     */
    private final AtomicBoolean refreshInProgress = new AtomicBoolean(false);

    @Autowired
    public PokemonDataLoader(ResourceLoader resourceLoader,
                             ObjectMapper objectMapper,
                             PokemonProperties properties,
                             PokeApiClient pokeApiClient) {
        this.resourceLoader = resourceLoader;
        this.objectMapper = objectMapper;
        this.resourceLocation = properties.data().resource();
        this.refreshEnabled = properties.api().refreshEnabled();
        this.pokeApiClient = pokeApiClient;
    }

    /**
     * Carga el catálogo al arrancar desde el snapshot empaquetado. El refresco desde la
     * PokeAPI ocurre después del arranque de forma asíncrona ({@link #refreshAfterStartup()});
     * el arranque nunca falla por un problema con la API externa.
     */
    @PostConstruct
    public void load() {
        this.pokemons = loadSnapshot();
        log.info("Catálogo de Pokémon cargado desde el snapshot empaquetado: {} registros", this.pokemons.size());
    }

    /**
     * Catálogo de Pokémon en memoria. Invariante: no es {@code null} tras {@link #load()}
     * (@PostConstruct); el refresco lo reemplaza de forma atómica cuando la PokeAPI responde.
     */
    public List<Pokemon> getPokemons() {
        return pokemons;
    }

    /**
     * Refresca el catálogo desde la PokeAPI delegando el ciclo (obtención, reintentos y
     * backoff) en {@link PokeApiClient#fetchCatalog()}. Al éxito reemplaza el catálogo de
     * forma atómica; si el cliente agota los intentos conserva el último catálogo válido
     * (snapshot empaquetado o refresco anterior) y loguea un warning. Una invocación
     * solapada (mientras hay un refresco en curso) se descarta sin llegar al cliente.
     */
    public void refreshFromPokeApi() {
        if (!refreshInProgress.compareAndSet(false, true)) {
            log.debug("Refresco del catálogo ya en curso; se descarta la invocación solapada");
            return;
        }
        try {
            // Todo o nada por ciclo (design D2): el cliente devuelve el catálogo completo o
            // lanza; la asignación única del campo volatile es lo que hace el reemplazo atómico.
            List<Pokemon> fetched = pokeApiClient.fetchCatalog();
            this.pokemons = fetched;
            log.info("Catálogo de Pokémon refrescado desde PokeAPI: {} registros", fetched.size());
        } catch (RuntimeException e) {
            log.warn("No se pudo refrescar el catálogo desde PokeAPI ({}); "
                    + "se conserva el catálogo anterior", e.getMessage());
        } finally {
            refreshInProgress.set(false);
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
}
