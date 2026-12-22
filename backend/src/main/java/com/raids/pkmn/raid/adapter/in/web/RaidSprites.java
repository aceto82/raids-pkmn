package com.raids.pkmn.raid.adapter.in.web;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Sprites del jefe de una raid: imagen oficial normal y variante shiny, con la
 * misma forma JSON que el endpoint de pokémon ({@code front_default} /
 * {@code front_shiny}) (change unify-sprite-urls-and-sanitizer-api).
 */
public record RaidSprites(
        @JsonProperty("front_default") String frontDefault,
        @JsonProperty("front_shiny") String frontShiny) {
}
