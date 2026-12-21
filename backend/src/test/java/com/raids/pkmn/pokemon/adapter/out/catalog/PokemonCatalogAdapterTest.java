package com.raids.pkmn.pokemon.adapter.out.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.raids.pkmn.pokemon.application.port.out.PokemonPage;
import com.raids.pkmn.pokemon.domain.Pokemon;
import com.raids.pkmn.pokemon.domain.PokemonSprites;

/**
 * Test unitario de {@link PokemonCatalogAdapter} sobre datos en memoria.
 */
class PokemonCatalogAdapterTest {

    private static final PokemonSprites SPRITES =
            new PokemonSprites("https://cdn.example.com/1.png", "https://cdn.example.com/1-shiny.png");

    private static final List<Pokemon> FIXTURE = List.of(
            new Pokemon(1L, "Pikachu", List.of("electric"), "https://cdn.example.com/1.png", SPRITES),
            new Pokemon(25L, "Charizard", List.of("fire", "flying"), "https://cdn.example.com/25.png", SPRITES),
            new Pokemon(150L, "Mewtwo", List.of("psychic"), "https://cdn.example.com/150.png", SPRITES),
            new Pokemon(151L, "Mew", List.of("psychic"), "https://cdn.example.com/151.png", SPRITES));

    /** Catálogo distinto al de {@link #FIXTURE}: simula el reemplazo atómico del refresco asíncrono. */
    private static final List<Pokemon> REFRESHED_FIXTURE = List.of(
            new Pokemon(6L, "Charmander", List.of("fire"), "https://cdn.example.com/6.png", SPRITES));

    private PokemonCatalogAdapter repository;

    @BeforeEach
    void setUp() {
        PokemonDataLoader dataLoader = mock(PokemonDataLoader.class);
        when(dataLoader.getPokemons()).thenReturn(FIXTURE);
        repository = new PokemonCatalogAdapter(dataLoader);
    }

    @Test
    void findAllReturnsAllItems() {
        PokemonPage<Pokemon> result = repository.findAll(0, 10);

        assertThat(result.content()).hasSize(4);
        assertThat(result.totalElements()).isEqualTo(4);
        assertThat(result.totalPages()).isEqualTo(1);
    }

    @Test
    void findAllBySearchIsCaseInsensitive() {
        PokemonPage<Pokemon> result = repository.findAllBySearch("chari", 0, 10);

        assertThat(result.content()).hasSize(1);
        assertThat(result.content().get(0).name()).isEqualTo("Charizard");
    }

    @Test
    void findAllBySearchMatchesPartialNames() {
        PokemonPage<Pokemon> result = repository.findAllBySearch("MEW", 0, 10);

        assertThat(result.content()).hasSize(2);
        assertThat(result.content()).allSatisfy(pokemon ->
                assertThat(pokemon.name()).contains("Mew"));
    }

    @Test
    void findAllBySearchReturnsEmptyWhenNoMatch() {
        PokemonPage<Pokemon> result = repository.findAllBySearch("xxxxnoexiste", 0, 10);

        assertThat(result.content()).isEmpty();
        assertThat(result.totalElements()).isEqualTo(0);
    }

    @Test
    void findByIdReturnsPokemonWhenItExists() {
        Optional<Pokemon> result = repository.findById(25L);

        assertThat(result).isPresent();
        assertThat(result.get().name()).isEqualTo("Charizard");
    }

    @Test
    void findByIdReturnsEmptyWhenItDoesNotExist() {
        Optional<Pokemon> result = repository.findById(999999L);

        assertThat(result).isEmpty();
    }

    @Test
    void servesCatalogRefreshedByLoaderWithoutRestart() {
        PokemonDataLoader dataLoader = mock(PokemonDataLoader.class);
        when(dataLoader.getPokemons()).thenReturn(FIXTURE);
        PokemonCatalogAdapter repository = new PokemonCatalogAdapter(dataLoader);

        assertThat(repository.findById(25L)).isPresent();

        // El refresco asíncrono reemplaza de forma atómica el catálogo del loader.
        when(dataLoader.getPokemons()).thenReturn(REFRESHED_FIXTURE);

        assertThat(repository.findById(25L)).isEmpty();
        Optional<Pokemon> refreshed = repository.findById(6L);
        assertThat(refreshed).isPresent();
        assertThat(refreshed.get().name()).isEqualTo("Charmander");
        assertThat(repository.findAll(0, 10).content())
                .extracting(Pokemon::id)
                .containsExactly(6L);
        assertThat(repository.findAllBySearch("charmander", 0, 10).content()).hasSize(1);
    }

    @Test
    void findAllPaginatesResults() {
        PokemonPage<Pokemon> result = repository.findAll(1, 2);

        assertThat(result.content()).hasSize(2);
        assertThat(result.totalElements()).isEqualTo(4);
        assertThat(result.totalPages()).isEqualTo(2);
        assertThat(result.content().get(0).id()).isEqualTo(150L);
    }

    // --- findAllByIds (change decouple-raid-service, hallazgo 9) ---

    @Test
    void findAllByIdsReturnsOnlyExistingIdsIndexedByKey() {
        Map<Long, Pokemon> result = repository.findAllByIds(List.of(1L, 25L, 999999L));

        assertThat(result).containsOnlyKeys(1L, 25L);
        assertThat(result.get(1L).name()).isEqualTo("Pikachu");
        assertThat(result.get(25L).name()).isEqualTo("Charizard");
    }

    @Test
    void findAllByIdsWithEmptyCollectionReturnsEmptyMap() {
        assertThat(repository.findAllByIds(List.of())).isEmpty();
    }

    @Test
    void findAllByIdsWithDuplicateIdsReturnsSingleEntryPerId() {
        Map<Long, Pokemon> result = repository.findAllByIds(List.of(150L, 150L, 151L));

        assertThat(result).containsOnlyKeys(150L, 151L);
    }

    @Test
    void findAllByIdsFollowsCatalogRefreshWithoutRestart() {
        PokemonDataLoader dataLoader = mock(PokemonDataLoader.class);
        when(dataLoader.getPokemons()).thenReturn(FIXTURE);
        PokemonCatalogAdapter repository = new PokemonCatalogAdapter(dataLoader);
        assertThat(repository.findAllByIds(List.of(25L))).containsOnlyKeys(25L);

        // El refresco asíncrono reemplaza de forma atómica el catálogo del loader.
        when(dataLoader.getPokemons()).thenReturn(REFRESHED_FIXTURE);

        assertThat(repository.findAllByIds(List.of(25L))).isEmpty();
        assertThat(repository.findAllByIds(List.of(6L))).containsOnlyKeys(6L);
    }
}
