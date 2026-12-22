package com.raids.pkmn.raid.adapter.out.directory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.raids.pkmn.pokemon.application.PokemonDetailView;
import com.raids.pkmn.pokemon.application.PokemonReadService;
import com.raids.pkmn.raid.application.port.out.PokemonView;

/**
 * Tests unitarios de {@link PokemonDirectoryAdapter}: traducción del vocabulario
 * de {@code raid} ({@code int bossId}) al {@code Long} del catálogo y mapeo
 * {@code PokemonDetailView} → {@link PokemonView}, incluyendo el caso de Pokémon
 * sin sprites.
 */
@ExtendWith(MockitoExtension.class)
class PokemonDirectoryAdapterTest {

    @Mock
    private PokemonReadService pokemonReadService;

    @InjectMocks
    private PokemonDirectoryAdapter adapter;

    private PokemonDetailView pokemon(long id, String frontDefault, String frontShiny) {
        return new PokemonDetailView(id, "mewtwo", List.of("psychic"), frontDefault, frontShiny);
    }

    @Test
    void findByIdConvertsBossIdToLongAndMapsSprites() {
        when(pokemonReadService.findById(150L)).thenReturn(Optional.of(pokemon(150L, "https://sprite/front.png", "https://sprite/shiny.png")));

        Optional<PokemonView> result = adapter.findById(150);

        assertThat(result).isPresent();
        assertThat(result.get().frontDefault()).isEqualTo("https://sprite/front.png");
        assertThat(result.get().frontShiny()).isEqualTo("https://sprite/shiny.png");
        verify(pokemonReadService).findById(150L);
    }

    @Test
    void findByIdReturnsEmptyWhenMissing() {
        when(pokemonReadService.findById(999999L)).thenReturn(Optional.empty());

        assertThat(adapter.findById(999999)).isEmpty();
    }

    @Test
    void findAllByIdsConvertsIdsToLongAndKeysBackToInteger() {
        when(pokemonReadService.findAllByIds(List.of(150L, 25L)))
                .thenReturn(Map.of(150L, pokemon(150L, "https://sprite/front.png", "https://sprite/shiny.png"),
                        25L, pokemon(25L, "https://sprite/front.png", "https://sprite/shiny.png")));

        Map<Integer, PokemonView> result = adapter.findAllByIds(List.of(150, 25));

        assertThat(result).containsOnlyKeys(150, 25);
        assertThat(result.get(150).frontShiny()).isEqualTo("https://sprite/shiny.png");
        // El adapter traduce el vocabulario de raid (int) al del catálogo (Long).
        ArgumentCaptor<List<Long>> ids = ArgumentCaptor.forClass(List.class);
        verify(pokemonReadService).findAllByIds(ids.capture());
        assertThat(ids.getValue()).containsExactly(150L, 25L);
    }

    @Test
    void findAllByIdsSkipsMissingIds() {
        when(pokemonReadService.findAllByIds(List.of(150L, 999999L)))
                .thenReturn(Map.of(150L, pokemon(150L, "https://sprite/front.png", "https://sprite/shiny.png")));

        Map<Integer, PokemonView> result = adapter.findAllByIds(List.of(150, 999999));

        assertThat(result).containsOnlyKeys(150);
    }

    @Test
    void findAllByIdsMapsPokemonWithoutSpritesToNullFields() {
        when(pokemonReadService.findAllByIds(List.of(150L)))
                .thenReturn(Map.of(150L, pokemon(150L, null, null)));

        Map<Integer, PokemonView> result = adapter.findAllByIds(List.of(150));

        assertThat(result).containsOnlyKeys(150);
        assertThat(result.get(150).frontDefault()).isNull();
        assertThat(result.get(150).frontShiny()).isNull();
    }

    @Test
    void findAllByIdsWithEmptyCollectionReturnsEmptyMap() {
        when(pokemonReadService.findAllByIds(List.of())).thenReturn(Map.of());

        assertThat(adapter.findAllByIds(List.of())).isEmpty();
    }
}
