package com.raids.pkmn.pokemon.model;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Sprites de un Pokémon: imagen frontal normal y variante shiny.
 */
public record PokemonSprites(
        @JsonProperty("front_default") String frontDefault,
        @JsonProperty("front_shiny") String frontShiny) {
}
