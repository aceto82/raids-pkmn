package com.raids.pkmn.pokemon.application;

import java.util.List;

/**
 * Vista de aplicación de un Pokémon para la lista: id, nombre, tipos y URL del
 * sprite normal. Sin tipos de dominio ni web.
 */
public record PokemonSummaryView(Long id, String name, List<String> types, String spriteUrl) {
}
