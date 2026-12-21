package com.raids.pkmn.raid.domain;

import java.time.Duration;
import java.time.OffsetDateTime;

import com.raids.pkmn.raid.domain.exception.InvalidRaidScheduleException;

/**
 * Política de ventanas temporales del dominio de raid: gobierna la actividad
 * de una raid (20 minutos después de su hora establecida), la ventana máxima
 * de publicación (hasta 3 horas por delante del reloj del servidor) y la
 * retención (24 horas después de la hora establecida).
 */
public final class RaidSchedule {

    /** Una raid está activa hasta este margen después de su hora establecida. */
    public static final Duration ACTIVE_WINDOW = Duration.ofMinutes(20);

    /** Ventana máxima de publicación: hasta 3 horas por delante del reloj del servidor. */
    public static final Duration MAX_SCHEDULE_AHEAD = Duration.ofHours(3);

    /** Retención: las raids se eliminan 24 horas después de su hora establecida. */
    public static final Duration RETENTION = Duration.ofHours(24);

    private RaidSchedule() {
    }

    /** Indica si una raid con la hora dada sigue activa en el instante {@code now}. */
    public static boolean isActive(OffsetDateTime raidTime, OffsetDateTime now) {
        return raidTime.plus(ACTIVE_WINDOW).isAfter(now);
    }

    /**
     * Valida la hora de publicación contra el reloj del servidor: debe ser
     * posterior o igual a {@code now} y no superar las 3 horas por delante.
     *
     * @throws InvalidRaidScheduleException si la hora es nula o queda fuera de la ventana
     */
    public static void validatePublication(OffsetDateTime raidTime, OffsetDateTime now) {
        if (raidTime == null) {
            throw new InvalidRaidScheduleException("La hora de la raid es obligatoria");
        }
        if (raidTime.isBefore(now)) {
            throw new InvalidRaidScheduleException(
                    "La hora de la raid no puede ser anterior a la hora actual del servidor");
        }
        if (raidTime.isAfter(now.plus(MAX_SCHEDULE_AHEAD))) {
            throw new InvalidRaidScheduleException(
                    "La hora de la raid no puede ser más de 3 horas posterior a la hora actual del servidor");
        }
    }
}
