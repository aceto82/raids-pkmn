package com.raids.pkmn.raid.adapter.in.web;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.raids.pkmn.gym.adapter.in.web.GymResponse;
import com.raids.pkmn.level.adapter.in.web.LevelResponse;
import com.raids.pkmn.raid.domain.Raid;

/**
 * Respuesta JSON de una raid convocada (change add-raid-persistence-and-realtime).
 *
 * Incluye los datos del gimnasio y del nivel (para pintar la tarjeta sin
 * consultas extra), los sprites del jefe anidados ({@link RaidSprites}: oficial
 * normal y shiny), el conteo de confirmados ({@code initialConfirmed} más las
 * confirmaciones en la app) y si el usuario actual confirmó asistencia.
 */
public record RaidResponse(
        UUID id,
        GymResponse gym,
        int bossId,
        String bossName,
        List<String> bossTypes,
        boolean bossShiny,
        boolean bossDark,
        RaidSprites sprites,
        LevelResponse level,
        String gymColor,
        boolean weatherBoosted,
        int round,
        OffsetDateTime raidTime,
        int confirmedCount,
        boolean confirmedByMe,
        boolean canDelete,
        String createdBy,
        /** Distancia en km (1 decimal) desde el punto del filtro de cercanía al
         *  gimnasio de la raid; {@code null} y omitida sin filtro activo. */
        @JsonInclude(JsonInclude.Include.NON_NULL) Double distanceKm) {

    /**
     * Construye la respuesta a partir de la raid y sus datos dependientes ya
     * resueltos (el servicio los obtiene en lote para el listado y de a una
     * raid para las operaciones individuales).
     */
    public static RaidResponse of(Raid raid, GymResponse gym, LevelResponse level, RaidSprites sprites,
                                  List<String> bossTypes, int confirmedCount,
                                  boolean confirmedByMe, boolean canDelete, Double distanceKm) {
        return new RaidResponse(
                raid.getId(),
                gym,
                raid.getBossId(),
                raid.getBossName(),
                bossTypes,
                raid.isBossShiny(),
                raid.isBossDark(),
                sprites,
                level,
                raid.getGymColor(),
                raid.isWeatherBoosted(),
                raid.getRound(),
                raid.getRaidTime(),
                confirmedCount,
                confirmedByMe,
                canDelete,
                raid.getCreatedBy(),
                distanceKm);
    }
}