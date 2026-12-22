package com.raids.pkmn.raid.adapter.in.web;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Cuerpo de la petición de publicación de una raid (change
 * add-raid-persistence-and-realtime).
 *
 * {@code raidTime} llega en ISO-8601 con el offset de la zona horaria del
 * cliente; el backend lo valida como instante absoluto contra su propio reloj.
 *
 * Las restricciones de Bean Validation (change add-raid-request-validation)
 * espejan el esquema de la base de datos y los límites del formulario del
 * frontend: los cuerpos que las incumplen se rechazan con 400 antes de tocar
 * la base de datos. Los rangos de {@code round} y {@code initialConfirmed}
 * provienen de los límites del formulario (ronda 1–6, confirmados 1–20); la
 * ventana horaria se valida en el servicio contra el reloj del servidor.
 *
 * {@code gymColor} se restringe a los colores de gimnasio del juego ({@code
 * blue}, {@code red}, {@code yellow}, {@code white}), cerrando el trade-off
 * aplazado en add-raid-request-validation (change close-backend-minor-findings).
 */
public record RaidCreateRequest(
        @NotNull UUID gymId,
        @Positive int bossId,
        @NotBlank @Size(max = 255) String bossName,
        @Size(max = 2) List<String> bossTypes,
        boolean bossShiny,
        boolean bossDark,
        @NotNull UUID levelId,
        @NotNull @Size(max = 10) @Pattern(regexp = "blue|red|yellow|white") String gymColor,
        boolean weatherBoosted,
        @Min(1) @Max(6) int round,
        @Min(1) @Max(20) int initialConfirmed,
        @NotNull OffsetDateTime raidTime) {
}