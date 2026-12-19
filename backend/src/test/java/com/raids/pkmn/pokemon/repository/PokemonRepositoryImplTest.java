package com.raids.pkmn.pokemon.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import com.raids.pkmn.pokemon.data.PokemonDataLoader;
import com.raids.pkmn.pokemon.model.PokemonInfoRecord;
import com.raids.pkmn.pokemon.model.PokemonSprites;

/**
 * Test unitario de {@link PokemonRepositoryImpl} sobre datos en memoria.
 */
class PokemonRepositoryImplTest {

    private static final PokemonSprites SPRITES =
            new PokemonSprites("https://cdn.example.com/1.png", "https://cdn.example.com/1-shiny.png");

    private static final List<PokemonInfoRecord> FIXTURE = List.of(
            new PokemonInfoRecord(1L, "Pikachu", List.of("electric"), "https://cdn.example.com/1.png", SPRITES),
            new PokemonInfoRecord(25L, "Charizard", List.of("fire", "flying"), "https://cdn.example.com/25.png", SPRITES),
            new PokemonInfoRecord(150L, "Mewtwo", List.of("psychic"), "https://cdn.example.com/150.png", SPRITES),
            new PokemonInfoRecord(151L, "Mew", List.of("psychic"), "https://cdn.example.com/151.png", SPRITES));

    /** Catálogo distinto al de {@link #FIXTURE}: simula el reemplazo atómico del refresco asíncrono. */
    private static final List<PokemonInfoRecord> REFRESHED_FIXTURE = List.of(
            new PokemonInfoRecord(6L, "Charmander", List.of("fire"), "https://cdn.example.com/6.png", SPRITES));

    private static final Pageable PAGE = PageRequest.of(0, 10);

    private PokemonRepositoryImpl repository;

    @BeforeEach
    void setUp() {
        PokemonDataLoader dataLoader = mock(PokemonDataLoader.class);
        when(dataLoader.getPokemons()).thenReturn(FIXTURE);
        repository = new PokemonRepositoryImpl(dataLoader);
    }

    @Test
    void findAllReturnsAllItems() {
        Page<PokemonInfoRecord> result = repository.findAll(PAGE);

        assertThat(result.getContent()).hasSize(4);
        assertThat(result.getTotalElements()).isEqualTo(4);
        assertThat(result.getTotalPages()).isEqualTo(1);
    }

    @Test
    void findAllBySearchIsCaseInsensitive() {
        Page<PokemonInfoRecord> result = repository.findAllBySearch("chari", PAGE);

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).name()).isEqualTo("Charizard");
    }

    @Test
    void findAllBySearchMatchesPartialNames() {
        Page<PokemonInfoRecord> result = repository.findAllBySearch("MEW", PAGE);

        assertThat(result.getContent()).hasSize(2);
        assertThat(result.getContent()).allSatisfy(pokemon ->
                assertThat(pokemon.name()).contains("Mew"));
    }

    @Test
    void findAllBySearchReturnsEmptyWhenNoMatch() {
        Page<PokemonInfoRecord> result = repository.findAllBySearch("xxxxnoexiste", PAGE);

        assertThat(result.getContent()).isEmpty();
        assertThat(result.getTotalElements()).isEqualTo(0);
    }

    @Test
    void findByIdReturnsPokemonWhenItExists() {
        Optional<PokemonInfoRecord> result = repository.findById(25L);

        assertThat(result).isPresent();
        assertThat(result.get().name()).isEqualTo("Charizard");
    }

    @Test
    void findByIdReturnsEmptyWhenItDoesNotExist() {
        Optional<PokemonInfoRecord> result = repository.findById(999999L);

        assertThat(result).isEmpty();
    }

    @Test
    void servesCatalogRefreshedByLoaderWithoutRestart() {
        PokemonDataLoader dataLoader = mock(PokemonDataLoader.class);
        when(dataLoader.getPokemons()).thenReturn(FIXTURE);
        PokemonRepositoryImpl repository = new PokemonRepositoryImpl(dataLoader);

        assertThat(repository.findById(25L)).isPresent();

        // El refresco asíncrono reemplaza de forma atómica el catálogo del loader.
        when(dataLoader.getPokemons()).thenReturn(REFRESHED_FIXTURE);

        assertThat(repository.findById(25L)).isEmpty();
        Optional<PokemonInfoRecord> refreshed = repository.findById(6L);
        assertThat(refreshed).isPresent();
        assertThat(refreshed.get().name()).isEqualTo("Charmander");
        assertThat(repository.findAll(PAGE).getContent())
                .extracting(PokemonInfoRecord::id)
                .containsExactly(6L);
        assertThat(repository.findAllBySearch("charmander", PAGE).getContent()).hasSize(1);
    }

    @Test
    void findAllPaginatesResults() {
        Page<PokemonInfoRecord> result = repository.findAll(PageRequest.of(1, 2));

        assertThat(result.getContent()).hasSize(2);
        assertThat(result.getTotalElements()).isEqualTo(4);
        assertThat(result.getTotalPages()).isEqualTo(2);
        assertThat(result.getContent().get(0).id()).isEqualTo(150L);
    }

    // --- findAllByIds (change decouple-raid-service, hallazgo 9) ---

    @Test
    void findAllByIdsReturnsOnlyExistingIdsIndexedByKey() {
        Map<Long, PokemonInfoRecord> result = repository.findAllByIds(List.of(1L, 25L, 999999L));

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
        Map<Long, PokemonInfoRecord> result = repository.findAllByIds(List.of(150L, 150L, 151L));

        assertThat(result).containsOnlyKeys(150L, 151L);
    }

    @Test
    void findAllByIdsFollowsCatalogRefreshWithoutRestart() {
        PokemonDataLoader dataLoader = mock(PokemonDataLoader.class);
        when(dataLoader.getPokemons()).thenReturn(FIXTURE);
        PokemonRepositoryImpl repository = new PokemonRepositoryImpl(dataLoader);
        assertThat(repository.findAllByIds(List.of(25L))).containsOnlyKeys(25L);

        // El refresco asíncrono reemplaza de forma atómica el catálogo del loader.
        when(dataLoader.getPokemons()).thenReturn(REFRESHED_FIXTURE);

        assertThat(repository.findAllByIds(List.of(25L))).isEmpty();
        assertThat(repository.findAllByIds(List.of(6L))).containsOnlyKeys(6L);
    }
}
