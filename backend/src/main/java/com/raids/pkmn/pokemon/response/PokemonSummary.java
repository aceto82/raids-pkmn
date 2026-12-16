package com.raids.pkmn.pokemon.response;

import java.util.List;

import com.raids.pkmn.pokemon.model.PokemonInfoRecord;

/**
 * Resumen de un Pokémon para la lista: id, nombre, tipos y URL del sprite normal.
 */
public record PokemonSummary(Long id, String name, List<String> types, String spriteUrl) {

    public static PokemonSummary from(PokemonInfoRecord pokemon) {
        return new PokemonSummary(pokemon.id(), pokemon.name(), pokemon.types(), pokemon.spriteUrl());
    }
}
