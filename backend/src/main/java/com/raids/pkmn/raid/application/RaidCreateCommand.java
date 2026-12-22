package com.raids.pkmn.raid.application;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Command de publicación de una raid (change decouple-raid-service): contrato de
 * entrada del caso de uso {@link RaidWriteService#create}, independiente de la capa web.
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
}
