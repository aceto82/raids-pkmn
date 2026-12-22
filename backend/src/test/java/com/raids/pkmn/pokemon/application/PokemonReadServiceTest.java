package com.raids.pkmn.pokemon.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.raids.pkmn.pokemon.application.port.out.PokemonCatalog;
import com.raids.pkmn.pokemon.application.port.out.PokemonPage;
import com.raids.pkmn.pokemon.domain.Pokemon;
import com.raids.pkmn.pokemon.domain.PokemonSprites;
import com.raids.pkmn.pokemon.domain.exception.PokemonNotFoundException;

/**
 * Test unitario de {@link PokemonReadService}: dispatch de la búsqueda al
 * puerto de salida, mapeo a views de aplicación y detalle por ID.
 */
class PokemonReadServiceTest {

    private static final Pokemon POKEMON =
            new Pokemon(1L, "Pikachu", List.of("electric"), "https://cdn.example.com/1.png",
                    new PokemonSprites("https://cdn.example.com/1.png", "https://cdn.example.com/1-shiny.png"));

    private static final PokemonPage<Pokemon> PAGE = new PokemonPage<>(List.of(POKEMON), 0, 20, 1, 1);

    private PokemonCatalog pokemonCatalog;
    private PokemonReadService pokemonReadService;

    @BeforeEach
    void setUp() {
        pokemonCatalog = mock(PokemonCatalog.class);
        pokemonReadService = new PokemonReadService(pokemonCatalog);
    }

    @Test
    void searchWithoutFilterDelegatesToFindAll() {
        when(pokemonCatalog.findAll(0, 20)).thenReturn(PAGE);

        PokemonPage<PokemonSummaryView> result = pokemonReadService.search(null, 0, 20);

        assertThat(result.content()).containsExactly(
                new PokemonSummaryView(1L, "Pikachu", List.of("electric"), "https://cdn.example.com/1.png"));
        assertThat(result.page()).isEqualTo(0);
        assertThat(result.size()).isEqualTo(20);
        assertThat(result.totalElements()).isEqualTo(1);
        assertThat(result.totalPages()).isEqualTo(1);
        verify(pokemonCatalog).findAll(0, 20);
    }

    @Test
    void searchWithBlankFilterDelegatesToFindAll() {
        when(pokemonCatalog.findAll(0, 20)).thenReturn(PAGE);

        pokemonReadService.search("   ", 0, 20);

        verify(pokemonCatalog).findAll(0, 20);
    }

    @Test
    void searchWithFilterDelegatesToFindAllBySearch() {
        when(pokemonCatalog.findAllBySearch("chari", 0, 20)).thenReturn(PAGE);

        PokemonPage<PokemonSummaryView> result = pokemonReadService.search("chari", 0, 20);

        assertThat(result.content()).hasSize(1);
        verify(pokemonCatalog).findAllBySearch("chari", 0, 20);
    }

    @Test
    void getPokemonReturnsDetailWhenItExists() {
        when(pokemonCatalog.findById(1L)).thenReturn(Optional.of(POKEMON));

        assertThat(pokemonReadService.getPokemon(1L)).isEqualTo(new PokemonDetailView(1L, "Pikachu",
                List.of("electric"), "https://cdn.example.com/1.png", "https://cdn.example.com/1-shiny.png"));
    }

    @Test
    void getPokemonThrowsWhenItDoesNotExist() {
        when(pokemonCatalog.findById(999999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> pokemonReadService.getPokemon(999999L))
                .isInstanceOf(PokemonNotFoundException.class)
                .hasMessageContaining("999999");
    }

    @Test
    void findByIdMapsPokemonWithoutSpritesToNullFields() {
        Pokemon withoutSprites = new Pokemon(2L, "Ivysaur", List.of("grass"), "https://cdn.example.com/2.png", null);
        when(pokemonCatalog.findById(2L)).thenReturn(Optional.of(withoutSprites));

        assertThat(pokemonReadService.findById(2L))
                .contains(new PokemonDetailView(2L, "Ivysaur", List.of("grass"), null, null));
    }

    @Test
    void findAllByIdsMapsDomainToDetailViewsIndexedById() {
        when(pokemonCatalog.findAllByIds(List.of(1L))).thenReturn(Map.of(1L, POKEMON));

        assertThat(pokemonReadService.findAllByIds(List.of(1L))).containsOnlyKeys(1L);
        assertThat(pokemonReadService.findAllByIds(List.of(1L)).get(1L).frontShiny())
                .isEqualTo("https://cdn.example.com/1-shiny.png");
    }
}
