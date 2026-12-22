package com.raids.pkmn.pokemon.adapter.in.web;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * DTO web de los sprites de un Pokémon: imagen frontal normal y variante
 * shiny, serializados con los nombres de la API.
 */
public record PokemonSprites(
        @JsonProperty("front_default") String frontDefault,
        @JsonProperty("front_shiny") String frontShiny) {
}
