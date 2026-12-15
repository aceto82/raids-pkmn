package com.raids.pkmn.pokemon.model;

/**
 * Modelo de dominio de un Pokémon del catálogo.
 */
public record PokemonInfoRecord(Long id, String name, String spriteUrl, PokemonSprites sprites) {
}
