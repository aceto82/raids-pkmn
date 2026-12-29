package com.raids.pkmn.pokemon.adapter.out.scheduling;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.DefaultResourceLoader;

import com.raids.pkmn.pokemon.adapter.out.catalog.PokeApiClient;
import com.raids.pkmn.pokemon.adapter.out.catalog.PokemonDataLoader;
import com.raids.pkmn.pokemon.adapter.out.catalog.PokemonProperties;
import com.raids.pkmn.pokemon.domain.Pokemon;
import com.raids.pkmn.pokemon.domain.PokemonSprites;

import tools.jackson.databind.ObjectMapper;

/**
 * Test del job de refresco periódico (change periodic-pokemon-catalog-refresh,
 * extract-pokeapi-client): el método programado despacha el refresco en un thread virtual
 * —fuera del hilo del scheduler— hasta que el catálogo queda refrescado, y no despacha nada
 * con {@code refresh-enabled=false} (hermeticidad).
 */
class PokemonCatalogRefreshJobTest {

    private static final long PIKACHU_ID = 25L;
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private static final List<Pokemon> REFRESHED = List.of(new Pokemon(PIKACHU_ID, "pikachu",
            List.of("electric"), "https://sprites.test/25.png",
            new PokemonSprites("https://sprites.test/25.png", "https://sprites.test/shiny/25.png")));

    private static PokemonProperties properties(boolean refreshEnabled) {
        return new PokemonProperties(
                new PokemonProperties.Api("http://pokeapi.test", 2, Duration.ofSeconds(2), Duration.ofSeconds(5),
                        refreshEnabled, Duration.ofHours(6), 3, Duration.ofMillis(1)),
                new PokemonProperties.Data("classpath:test-pokemons.json"));
    }

    private static PokemonDataLoader newLoader(PokeApiClient pokeApiClient, PokemonProperties properties) {
        return new PokemonDataLoader(new DefaultResourceLoader(), OBJECT_MAPPER, properties, pokeApiClient);
    }

    /** Espera acotada a que el thread virtual del job aplique el refresco. */
    private static boolean awaitRefreshedCatalog(PokemonDataLoader loader) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (System.nanoTime() < deadline) {
            if (loader.getPokemons().stream().anyMatch(pokemon -> pokemon.id().equals(PIKACHU_ID))) {
                return true;
            }
            Thread.sleep(20);
        }
        return false;
    }

    @Test
    void scheduledRefreshDispatchesToVirtualThreadAndRefreshesCatalog() throws InterruptedException {
        PokeApiClient pokeApiClient = mock(PokeApiClient.class);
        when(pokeApiClient.fetchCatalog()).thenReturn(REFRESHED);

        PokemonProperties properties = properties(true);
        PokemonDataLoader loader = newLoader(pokeApiClient, properties);
        loader.load();
        PokemonCatalogRefreshJob job = new PokemonCatalogRefreshJob(loader, properties);

        job.refreshCatalog();

        assertThat(awaitRefreshedCatalog(loader)).isTrue();
        // El catálogo sirve los datos del cliente (pikachu), no el snapshot (bulbasaur).
        assertThat(loader.getPokemons()).isSameAs(REFRESHED);
        assertThat(loader.getPokemons().get(0).name()).isEqualTo("pikachu");
        assertThat(loader.getPokemons().get(0).types()).containsExactly("electric");
        verify(pokeApiClient).fetchCatalog();
    }

    @Test
    void doesNotRefreshWhenDisabled() {
        PokeApiClient pokeApiClient = mock(PokeApiClient.class);

        PokemonProperties properties = properties(false);
        PokemonDataLoader loader = newLoader(pokeApiClient, properties);
        loader.load();
        PokemonCatalogRefreshJob job = new PokemonCatalogRefreshJob(loader, properties);

        job.refreshCatalog();

        // Snapshot intacto y cero llamadas al cliente: el flag desactiva el refresco.
        assertThat(loader.getPokemons()).hasSize(1);
        assertThat(loader.getPokemons().get(0).name()).isEqualTo("bulbasaur");
        verifyNoInteractions(pokeApiClient);
    }
}
