package com.raids.pkmn.pokemon.response;

import com.raids.pkmn.pokemon.model.PokemonInfoRecord;
import com.raids.pkmn.pokemon.model.PokemonSprites;

/**
 * Respuesta JSON del detalle de un Pokémon con sus sprites normal y shiny.
 */
public record PokemonResponse(Long id, String name, PokemonSprites sprites) {

    public static PokemonResponse from(PokemonInfoRecord pokemon) {
        return new PokemonResponse(pokemon.id(), pokemon.name(), pokemon.sprites());
    }
}
