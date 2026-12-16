package com.raids.pkmn.raid.web;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Cuerpo de la petición de publicación de una raid (change
 * add-raid-persistence-and-realtime).
 *
 * {@code raidTime} llega en ISO-8601 con el offset de la zona horaria del
 * cliente; el backend lo valida como instante absoluto contra su propio reloj.
 */
public record RaidCreateRequest(
        UUID gymId,
        int bossId,
        String bossName,
        List<String> bossTypes,
        boolean bossShiny,
        boolean bossDark,
        UUID nivelId,
        String gymColor,
        boolean weatherBoosted,
        int round,
        int initialConfirmed,
        OffsetDateTime raidTime) {
}