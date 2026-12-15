package com.raids.pkmn.pokemon.data;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.raids.pkmn.pokemon.model.PokemonInfoRecord;

/**
 * Test de integración de {@link PokemonDataLoader}: el catálogo se carga al arrancar
 * y la lista resultante no está vacía.
 */
@SpringBootTest
class PokemonDataLoaderTest {

    @Autowired
    private PokemonDataLoader pokemonDataLoader;

    @Test
    void loadsNonEmptyCatalogFromClasspath() {
        List<PokemonInfoRecord> pokemons = pokemonDataLoader.getPokemons();

        assertThat(pokemons).isNotEmpty();
        assertThat(pokemons).allSatisfy(pokemon -> {
            assertThat(pokemon.id()).isNotNull();
            assertThat(pokemon.name()).isNotBlank();
            assertThat(pokemon.spriteUrl()).isNotBlank();
            assertThat(pokemon.sprites().frontDefault()).isNotBlank();
            assertThat(pokemon.sprites().frontShiny()).isNotBlank();
        });
    }
}
