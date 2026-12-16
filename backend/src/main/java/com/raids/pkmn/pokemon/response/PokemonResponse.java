package com.raids.pkmn.pokemon.response;

import java.util.List;

import com.raids.pkmn.pokemon.model.PokemonInfoRecord;
import com.raids.pkmn.pokemon.model.PokemonSprites;

/**
 * Respuesta JSON del detalle de un Pokémon con sus tipos y sus sprites normal y shiny.
 */
public record PokemonResponse(Long id, String name, List<String> types, PokemonSprites sprites) {

    public static PokemonResponse from(PokemonInfoRecord pokemon) {
        return new PokemonResponse(pokemon.id(), pokemon.name(), pokemon.types(), pokemon.sprites());
    }
}
