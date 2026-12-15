package com.raids.pkmn.pokemon.response;

import java.util.List;

import org.springframework.data.domain.Page;

import com.raids.pkmn.pokemon.model.PokemonInfoRecord;

/**
 * Respuesta JSON paginada de Pokémon con sus metadatos.
 */
public record PokemonPageResponse(List<PokemonSummary> content, int totalPages,
                                  long totalElements, int pageNumber, int pageSize) {

    public static PokemonPageResponse from(Page<PokemonInfoRecord> page) {
        return new PokemonPageResponse(
                page.getContent().stream().map(PokemonSummary::from).toList(),
                page.getTotalPages(),
                page.getTotalElements(),
                page.getNumber(),
                page.getSize());
    }
}
