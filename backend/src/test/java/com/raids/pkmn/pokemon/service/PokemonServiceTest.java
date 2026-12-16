package com.raids.pkmn.pokemon.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import com.raids.pkmn.pokemon.exception.PokemonNotFoundException;
import com.raids.pkmn.pokemon.model.PokemonInfoRecord;
import com.raids.pkmn.pokemon.model.PokemonSprites;
import com.raids.pkmn.pokemon.repository.PokemonRepository;

/**
 * Test unitario de {@link PokemonService}: dispatch de la búsqueda al repositorio
 * y detalle por ID.
 */
class PokemonServiceTest {

    private static final PokemonInfoRecord POKEMON =
            new PokemonInfoRecord(1L, "Pikachu", List.of("electric"), "https://cdn.example.com/1.png",
                    new PokemonSprites("https://cdn.example.com/1.png", "https://cdn.example.com/1-shiny.png"));

    private static final Pageable PAGE = PageRequest.of(0, 20);

    private PokemonRepository pokemonRepository;
    private PokemonService pokemonService;

    @BeforeEach
    void setUp() {
        pokemonRepository = mock(PokemonRepository.class);
        pokemonService = new PokemonService(pokemonRepository);
    }

    @Test
    void searchWithoutFilterDelegatesToFindAll() {
        Page<PokemonInfoRecord> expected = new PageImpl<>(List.of(POKEMON));
        when(pokemonRepository.findAll(PAGE)).thenReturn(expected);

        Page<PokemonInfoRecord> result = pokemonService.search(null, 0, 20);

        assertThat(result).isSameAs(expected);
        verify(pokemonRepository).findAll(PAGE);
    }

    @Test
    void searchWithBlankFilterDelegatesToFindAll() {
        Page<PokemonInfoRecord> expected = new PageImpl<>(List.of(POKEMON));
        when(pokemonRepository.findAll(PAGE)).thenReturn(expected);

        Page<PokemonInfoRecord> result = pokemonService.search("   ", 0, 20);

        assertThat(result).isSameAs(expected);
        verify(pokemonRepository).findAll(PAGE);
    }

    @Test
    void searchWithFilterDelegatesToFindAllBySearch() {
        Page<PokemonInfoRecord> expected = new PageImpl<>(List.of(POKEMON));
        when(pokemonRepository.findAllBySearch("chari", PAGE)).thenReturn(expected);

        Page<PokemonInfoRecord> result = pokemonService.search("chari", 0, 20);

        assertThat(result).isSameAs(expected);
        verify(pokemonRepository).findAllBySearch("chari", PAGE);
    }

    @Test
    void getPokemonReturnsPokemonWhenItExists() {
        when(pokemonRepository.findById(1L)).thenReturn(Optional.of(POKEMON));

        assertThat(pokemonService.getPokemon(1L)).isEqualTo(POKEMON);
    }

    @Test
    void getPokemonThrowsWhenItDoesNotExist() {
        when(pokemonRepository.findById(999999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> pokemonService.getPokemon(999999L))
                .isInstanceOf(PokemonNotFoundException.class)
                .hasMessageContaining("999999");
    }
}
