package com.raids.pkmn.pokemon.adapter.in.web;

import java.util.List;

/**
 * Respuesta JSON del detalle de un Pokémon con sus tipos y sus sprites normal y shiny.
 */
public record PokemonResponse(Long id, String name, List<String> types, PokemonSprites sprites) {
}
