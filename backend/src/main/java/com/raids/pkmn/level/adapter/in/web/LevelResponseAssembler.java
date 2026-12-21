package com.raids.pkmn.level.adapter.in.web;

import com.raids.pkmn.level.application.LevelView;

/**
 * Mapeo de las vistas de aplicación ({@link LevelView}) a los DTOs de respuesta
 * de la API.
 */
public final class LevelResponseAssembler {

    private LevelResponseAssembler() {
    }

    public static LevelResponse toResponse(LevelView view) {
        return new LevelResponse(view.id(), view.description(), view.icon(), view.status());
    }
}
