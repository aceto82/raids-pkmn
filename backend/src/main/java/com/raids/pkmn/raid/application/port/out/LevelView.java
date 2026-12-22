package com.raids.pkmn.raid.application.port.out;

import java.util.UUID;

/**
 * View propia del feature {@code raid} con los datos de un nivel de incursión que
 * el caso de uso necesita (change decouple-raid-service, nivel N2). Los puertos de
 * {@code raid/port} la devuelven en lugar de la entidad {@code Level}, de modo que
 * {@code RaidService} no conoce tipos del feature {@code level}; el mapeo desde la
 * entidad vive en {@link com.raids.pkmn.raid.adapter.out.directory.LevelDirectoryAdapter}.
 */
public record LevelView(
        UUID id,
        String description,
        String icon,
        String status) {
}
