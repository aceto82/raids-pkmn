package com.raids.pkmn.pokemon.application;

import java.util.List;

/**
 * Vista de aplicación del detalle de un Pokémon: id, nombre, tipos y sprites
 * normal y shiny en campos planos. Cuando el Pokémon no trae sprites, ambos
 * campos son {@code null}.
 */
public record PokemonDetailView(Long id, String name, List<String> types, String frontDefault, String frontShiny) {
}
