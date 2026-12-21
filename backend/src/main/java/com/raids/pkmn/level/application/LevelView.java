package com.raids.pkmn.level.application;

import java.util.UUID;

/**
 * Vista de aplicación de un nivel de incursión: única forma con la que el caso
 * de uso expone un nivel. No conoce tipos de Spring Data, JPA ni web.
 */
public record LevelView(UUID id, String description, String icon, String status) {
}
