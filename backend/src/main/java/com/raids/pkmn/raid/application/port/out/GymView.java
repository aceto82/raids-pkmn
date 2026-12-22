package com.raids.pkmn.raid.application.port.out;

import java.util.UUID;

/**
 * View propia del feature {@code raid} con los datos de un gimnasio que el caso de
 * uso necesita (change decouple-raid-service, nivel N2). Los puertos de
 * {@code raid/port} la devuelven en lugar de la entidad {@code Gym}, de modo que
 * {@code RaidService} no conoce tipos del feature {@code gym}; el mapeo desde la
 * entidad vive en {@link com.raids.pkmn.raid.adapter.out.directory.GymDirectoryAdapter}.
 */
public record GymView(
        UUID id,
        String name,
        String address,
        String city,
        double latitude,
        double longitude) {
}
