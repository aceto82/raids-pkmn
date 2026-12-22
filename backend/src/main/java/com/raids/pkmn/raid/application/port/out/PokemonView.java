package com.raids.pkmn.raid.application.port.out;

/**
 * View propia del feature {@code raid} con los sprites del jefe que el caso de
 * uso necesita (change decouple-raid-service, nivel N2). El puerto
 * {@link PokemonDirectory} la devuelve en lugar de la view de detalle del
 * catálogo de {@code pokemon}, de modo que {@code RaidService} no conoce tipos del feature
 * {@code pokemon}; el mapeo vive en
 * {@link com.raids.pkmn.raid.adapter.out.directory.PokemonDirectoryAdapter}.
 *
 * Los campos pueden ser {@code null} cuando el Pokémon del catálogo no trae
 * sprites; {@code RaidService} traduce ese caso a {@code sprites: null} en la
 * respuesta, conservando la semántica anterior.
 */
public record PokemonView(
        String frontDefault,
        String frontShiny) {
}
