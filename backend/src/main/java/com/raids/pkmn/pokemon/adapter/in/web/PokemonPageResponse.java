package com.raids.pkmn.pokemon.adapter.in.web;

import java.util.List;

/**
 * Respuesta JSON paginada de Pokémon con sus metadatos.
 */
public record PokemonPageResponse(List<PokemonSummary> content, int totalPages,
                                  long totalElements, int pageNumber, int pageSize) {
}
