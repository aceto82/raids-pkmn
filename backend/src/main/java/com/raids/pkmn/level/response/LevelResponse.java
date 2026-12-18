package com.raids.pkmn.level.response;

import java.util.UUID;

import com.raids.pkmn.level.entity.Level;

/**
 * Respuesta JSON de un nivel de incursión. Los nombres de los campos están en
 * inglés, coherentes con el resto de la API (change unify-naming-and-harden-raids);
 * la persistencia conserva los nombres físicos en español.
 */
public record LevelResponse(UUID id, String description, String icon, String status) {

    public static LevelResponse from(Level level) {
        return new LevelResponse(level.getId(), level.getDescription(), level.getIcon(), level.getStatus());
    }
}