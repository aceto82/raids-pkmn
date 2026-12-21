package com.raids.pkmn.pokemon.adapter.in.web;

import com.raids.pkmn.pokemon.application.PokemonDetailView;
import com.raids.pkmn.pokemon.application.PokemonSummaryView;
import com.raids.pkmn.pokemon.application.port.out.PokemonPage;

/**
 * Mapeo de las vistas de aplicación a los DTOs de respuesta de la API: único
 * lugar del adapter de entrada donde se ensamblan las respuestas.
 */
public final class PokemonResponseAssembler {

    private PokemonResponseAssembler() {
    }

    public static PokemonPageResponse toPageResponse(PokemonPage<PokemonSummaryView> page) {
        return new PokemonPageResponse(
                page.content().stream().map(PokemonResponseAssembler::toSummary).toList(),
                page.totalPages(), page.totalElements(), page.page(), page.size());
    }

    public static PokemonResponse toResponse(PokemonDetailView view) {
        return new PokemonResponse(view.id(), view.name(), view.types(), sprites(view));
    }

    private static PokemonSummary toSummary(PokemonSummaryView view) {
        return new PokemonSummary(view.id(), view.name(), view.types(), view.spriteUrl());
    }

    private static PokemonSprites sprites(PokemonDetailView view) {
        if (view.frontDefault() == null && view.frontShiny() == null) {
            return null;
        }
        return new PokemonSprites(view.frontDefault(), view.frontShiny());
    }
}
