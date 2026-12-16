package com.raids.pkmn.raid.response;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import com.raids.pkmn.gym.response.GymResponse;
import com.raids.pkmn.niveles.response.NivelResponse;
import com.raids.pkmn.raid.entity.Raid;

/**
 * Respuesta JSON de una raid convocada (change add-raid-persistence-and-realtime).
 *
 * Incluye los datos del gimnasio y del nivel (para pintar la tarjeta sin
 * consultas extra), los sprites del jefe (normal y shiny), el conteo de
 * confirmados ({@code initialConfirmed} más las confirmaciones en la app) y si
 * el usuario actual confirmó asistencia.
 */
public record RaidResponse(
        UUID id,
        GymResponse gym,
        int bossId,
        String bossName,
        List<String> bossTypes,
        boolean bossShiny,
        boolean bossDark,
        String spriteUrl,
        String shinySpriteUrl,
        NivelResponse nivel,
        String gymColor,
        boolean weatherBoosted,
        int round,
        OffsetDateTime raidTime,
        int confirmedCount,
        boolean confirmedByMe,
        boolean canDelete,
        String createdBy) {

    /**
     * Construye la respuesta a partir de la raid y sus datos dependientes ya
     * resueltos (el servicio los obtiene en lote para el listado y de a una
     * raid para las operaciones individuales).
     */
    public static RaidResponse of(Raid raid, GymResponse gym, NivelResponse nivel, String spriteUrl,
                                  String shinySpriteUrl, List<String> bossTypes, int confirmedCount,
                                  boolean confirmedByMe, boolean canDelete) {
        return new RaidResponse(
                raid.getId(),
                gym,
                raid.getBossId(),
                raid.getBossName(),
                bossTypes,
                raid.isBossShiny(),
                raid.isBossDark(),
                spriteUrl,
                shinySpriteUrl,
                nivel,
                raid.getGymColor(),
                raid.isWeatherBoosted(),
                raid.getRound(),
                raid.getRaidTime(),
                confirmedCount,
                confirmedByMe,
                canDelete,
                raid.getCreatedBy());
    }
}