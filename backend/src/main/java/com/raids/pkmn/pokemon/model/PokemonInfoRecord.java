package com.raids.pkmn.pokemon.model;

import java.util.List;

/**
 * Modelo de dominio de un Pokémon del catálogo.
 */
public record PokemonInfoRecord(Long id, String name, List<String> types, String spriteUrl, PokemonSprites sprites) {
}
