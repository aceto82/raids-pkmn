package com.raids.pkmn.raid.service;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import com.raids.pkmn.raid.web.RaidCreateRequest;

/**
 * Command de publicación de una raid (change decouple-raid-service): contrato de
 * entrada del caso de uso {@link RaidService#create}, independiente de la capa web.
 * La capa web mapea {@link RaidCreateRequest} —que conserva Bean Validation— a este
 * command campo a campo, de modo que el servicio no recibe DTOs de {@code raid.web}.
 */
public record RaidCreateCommand(
        UUID gymId,
        int bossId,
        String bossName,
        List<String> bossTypes,
        boolean bossShiny,
        boolean bossDark,
        UUID levelId,
        String gymColor,
        boolean weatherBoosted,
        int round,
        int initialConfirmed,
        OffsetDateTime raidTime) {

    /** Mapeo campo a campo desde el DTO web ya validado en el borde. */
    public static RaidCreateCommand from(RaidCreateRequest request) {
        return new RaidCreateCommand(
                request.gymId(),
                request.bossId(),
                request.bossName(),
                request.bossTypes(),
                request.bossShiny(),
                request.bossDark(),
                request.levelId(),
                request.gymColor(),
                request.weatherBoosted(),
                request.round(),
                request.initialConfirmed(),
                request.raidTime());
    }
}
