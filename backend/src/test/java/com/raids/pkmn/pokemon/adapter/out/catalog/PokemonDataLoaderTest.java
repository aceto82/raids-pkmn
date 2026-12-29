package com.raids.pkmn.pokemon.adapter.out.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.DefaultResourceLoader;

import com.raids.pkmn.pokemon.domain.Pokemon;
import com.raids.pkmn.pokemon.domain.PokemonSprites;

import tools.jackson.databind.ObjectMapper;

/**
 * Test unitario de {@link PokemonDataLoader} (change extract-pokeapi-client): el arranque
 * carga el snapshot empaquetado sin depender del cliente, el refresco reemplaza el catálogo
 * de forma atómica cuando {@link PokeApiClient#fetchCatalog()} tiene éxito y lo conserva
 * cuando el cliente falla, y la guarda anti-solapamiento descarta la invocación solapada
 * sin llegar al cliente. Las llamadas HTTP las cubre {@link PokeApiClientTest}.
 */
class PokemonDataLoaderTest {

    private static final String SPRITES_BASE =
            "https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/other/official-artwork/";
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    /** Catálogo que devolvería un refresco exitoso (id 25, no presente en el snapshot). */
    private static final List<Pokemon> REFRESHED = List.of(new Pokemon(25L, "pikachu", List.of("electric"),
            SPRITES_BASE + "25.png", new PokemonSprites(SPRITES_BASE + "25.png", SPRITES_BASE + "shiny/25.png")));

    private static PokemonProperties properties(boolean refreshEnabled) {
        return new PokemonProperties(
                new PokemonProperties.Api("http://pokeapi.test", 2, Duration.ofSeconds(2), Duration.ofSeconds(5),
                        refreshEnabled, Duration.ofHours(6), 3, Duration.ofMillis(1)),
                new PokemonProperties.Data("classpath:test-pokemons.json"));
    }

    private PokemonDataLoader newLoader(PokeApiClient pokeApiClient, boolean refreshEnabled) {
        return new PokemonDataLoader(new DefaultResourceLoader(), OBJECT_MAPPER,
                properties(refreshEnabled), pokeApiClient);
    }

    @Test
    void loadsSnapshotAtStartupWithoutConsultingTheClient() {
        PokeApiClient pokeApiClient = mock(PokeApiClient.class);

        PokemonDataLoader loader = newLoader(pokeApiClient, true);
        loader.load();

        assertThat(loader.getPokemons()).isNotEmpty();
        assertThat(loader.getPokemons().get(0).name()).isEqualTo("bulbasaur");
        assertThat(loader.getPokemons().get(0).types()).containsExactly("grass", "poison");
        verifyNoInteractions(pokeApiClient);
    }

    @Test
    void refreshReplacesCatalogAtomicallyWhenClientSucceeds() {
        PokeApiClient pokeApiClient = mock(PokeApiClient.class);
        when(pokeApiClient.fetchCatalog()).thenReturn(REFRESHED);

        PokemonDataLoader loader = newLoader(pokeApiClient, true);
        loader.load();
        loader.refreshFromPokeApi();

        List<Pokemon> pokemons = loader.getPokemons();
        assertThat(pokemons).hasSize(1);
        assertThat(pokemons).isSameAs(REFRESHED);
        assertThat(pokemons.get(0).name()).isEqualTo("pikachu");
        assertThat(pokemons.get(0).types()).containsExactly("electric");
    }

    @Test
    void refreshKeepsPreviousCatalogWhenClientFails() {
        PokeApiClient pokeApiClient = mock(PokeApiClient.class);
        // maxAttempts los aplica el cliente; el loader solo ve el fallo definitivo.
        when(pokeApiClient.fetchCatalog()).thenThrow(new IllegalStateException("La PokeAPI devolvió un catálogo vacío"));

        PokemonDataLoader loader = newLoader(pokeApiClient, true);
        loader.load();
        loader.refreshFromPokeApi();

        assertThat(loader.getPokemons()).hasSize(1);
        assertThat(loader.getPokemons().get(0).name()).isEqualTo("bulbasaur");
        assertThat(loader.getPokemons().get(0).types()).containsExactly("grass", "poison");
        verify(pokeApiClient).fetchCatalog();
    }

    @Test
    void concurrentRefreshIsSkippedByOverlapGuard() throws Exception {
        PokeApiClient pokeApiClient = mock(PokeApiClient.class);
        CountDownLatch firstCallStarted = new CountDownLatch(1);
        CountDownLatch releaseFirstCall = new CountDownLatch(1);
        when(pokeApiClient.fetchCatalog()).thenAnswer(invocation -> {
            firstCallStarted.countDown();
            releaseFirstCall.await();
            return REFRESHED;
        });

        PokemonDataLoader loader = newLoader(pokeApiClient, true);
        loader.load();

        Thread first = new Thread(loader::refreshFromPokeApi, "refresh-first");
        first.start();
        assertThat(firstCallStarted.await(5, TimeUnit.SECONDS)).isTrue();

        // Segunda invocación concurrente: la guarda la descarta sin llegar al cliente.
        Thread second = new Thread(loader::refreshFromPokeApi, "refresh-second");
        second.start();
        second.join(2000);
        assertThat(second.isAlive()).isFalse();
        // Mientras el primer refresco está en curso se sigue sirviendo el snapshot.
        assertThat(loader.getPokemons().get(0).name()).isEqualTo("bulbasaur");

        releaseFirstCall.countDown();
        first.join(5000);
        assertThat(first.isAlive()).isFalse();
        assertThat(loader.getPokemons()).isSameAs(REFRESHED);
        verify(pokeApiClient, times(1)).fetchCatalog();
    }
}
