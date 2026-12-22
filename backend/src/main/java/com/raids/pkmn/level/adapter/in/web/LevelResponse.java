package com.raids.pkmn.level.adapter.in.web;

import java.util.UUID;

/**
 * Respuesta JSON de un nivel de incursión. Los nombres de los campos están en
 * inglés, coherentes con el resto de la API (change unify-naming-and-harden-raids);
 * la persistencia conserva los nombres físicos en español.
 */
public record LevelResponse(UUID id, String description, String icon, String status) {
}
