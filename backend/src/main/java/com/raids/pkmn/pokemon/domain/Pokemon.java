package com.raids.pkmn.pokemon.domain;

import java.util.List;

/**
 * Entrada del catálogo de Pokémon. Es un record de dominio sin comportamiento:
 * el catálogo es solo de lectura y la única regla (filtro case-insensitive por
 * nombre) vive en el adapter de salida.
 */
public record Pokemon(Long id, String name, List<String> types, String spriteUrl, PokemonSprites sprites) {
}
