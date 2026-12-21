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

import com.raids.pkmn.pokemon.model.PokemonInfoRecord;
import com.raids.pkmn.pokemon.model.PokemonSprites;
import com.raids.pkmn.pokemon.repository.PokemonRepository;
import com.raids.pkmn.raid.application.port.out.PokemonView;

/**
 * Tests unitarios de {@link PokemonDirectoryAdapter} (change decouple-raid-service,
 * nivel N2): traducción del vocabulario de {@code raid} ({@code int bossId}) al
 * {@code Long} del catálogo y mapeo {@code PokemonInfoRecord} → {@link PokemonView},
 * incluyendo el caso de Pokémon sin sprites.
 */
@ExtendWith(MockitoExtension.class)
class PokemonDirectoryAdapterTest {

    private static final PokemonSprites SPRITES =
            new PokemonSprites("https://sprite/front.png", "https://sprite/shiny.png");

    @Mock
    private PokemonRepository pokemonRepository;

    @InjectMocks
    private PokemonDirectoryAdapter adapter;

    private PokemonInfoRecord pokemon(long id, PokemonSprites sprites) {
        return new PokemonInfoRecord(id, "mewtwo", List.of("psychic"), "https://sprite/front.png", sprites);
    }

    @Test
    void findByIdConvertsBossIdToLongAndMapsSprites() {
        when(pokemonRepository.findById(150L)).thenReturn(Optional.of(pokemon(150L, SPRITES)));

        Optional<PokemonView> result = adapter.findById(150);

        assertThat(result).isPresent();
        assertThat(result.get().frontDefault()).isEqualTo("https://sprite/front.png");
        assertThat(result.get().frontShiny()).isEqualTo("https://sprite/shiny.png");
        verify(pokemonRepository).findById(150L);
    }

    @Test
    void findByIdReturnsEmptyWhenMissing() {
        when(pokemonRepository.findById(999999L)).thenReturn(Optional.empty());

        assertThat(adapter.findById(999999)).isEmpty();
    }

    @Test
    void findAllByIdsConvertsIdsToLongAndKeysBackToInteger() {
        when(pokemonRepository.findAllByIds(List.of(150L, 25L)))
                .thenReturn(Map.of(150L, pokemon(150L, SPRITES), 25L, pokemon(25L, SPRITES)));

        Map<Integer, PokemonView> result = adapter.findAllByIds(List.of(150, 25));

        assertThat(result).containsOnlyKeys(150, 25);
        assertThat(result.get(150).frontShiny()).isEqualTo("https://sprite/shiny.png");
        // El adapter traduce el vocabulario de raid (int) al del catálogo (Long).
        ArgumentCaptor<List<Long>> ids = ArgumentCaptor.forClass(List.class);
        verify(pokemonRepository).findAllByIds(ids.capture());
        assertThat(ids.getValue()).containsExactly(150L, 25L);
    }

    @Test
    void findAllByIdsSkipsMissingIds() {
        when(pokemonRepository.findAllByIds(List.of(150L, 999999L)))
                .thenReturn(Map.of(150L, pokemon(150L, SPRITES)));

        Map<Integer, PokemonView> result = adapter.findAllByIds(List.of(150, 999999));

        assertThat(result).containsOnlyKeys(150);
    }

    @Test
    void findAllByIdsMapsPokemonWithoutSpritesToNullFields() {
        when(pokemonRepository.findAllByIds(List.of(150L)))
                .thenReturn(Map.of(150L, pokemon(150L, null)));

        Map<Integer, PokemonView> result = adapter.findAllByIds(List.of(150));

        assertThat(result).containsOnlyKeys(150);
        assertThat(result.get(150).frontDefault()).isNull();
        assertThat(result.get(150).frontShiny()).isNull();
    }

    @Test
    void findAllByIdsWithEmptyCollectionReturnsEmptyMap() {
        when(pokemonRepository.findAllByIds(List.of())).thenReturn(Map.of());

        assertThat(adapter.findAllByIds(List.of())).isEmpty();
    }
}
