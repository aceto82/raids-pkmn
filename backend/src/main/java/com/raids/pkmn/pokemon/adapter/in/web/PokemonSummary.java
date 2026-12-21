package com.raids.pkmn.pokemon.adapter.in.web;

import java.util.List;

/**
 * Resumen de un Pokémon para la lista: id, nombre, tipos y URL del sprite normal.
 */
public record PokemonSummary(Long id, String name, List<String> types, String spriteUrl) {
}
