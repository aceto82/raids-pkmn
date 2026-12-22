package com.raids.pkmn.raid.adapter.out.streaming;

import java.util.UUID;

import com.raids.pkmn.raid.application.RaidDetailView;

/**
 * Sobre de evento del stream SSE de raids.
 *
 * <p>Conjunto cerrado de tres eventos: {@link Created} ({@code raid_created}),
 * {@link AttendanceChanged} ({@code raid_attendance_changed}) y {@link Deleted}
 * ({@code raid_deleted}). El nombre de la variante es también el nombre del evento
 * SSE ({@link #type()}); {@link #data()} es el payload serializado a JSON.
 *
 * <p>{@code Created} transporta la vista de aplicación y su payload de cable
 * ({@link RaidSsePayload}) se construye al serializar; {@code AttendanceChanged}
 * y {@code Deleted} devuelven {@code this} como payload y Jackson serializa los
 * componentes del record ({@code raidId}, {@code confirmedCount} / {@code raidId});
 * {@code type()} no es componente del record y por tanto no se serializa.
 */
public sealed interface RaidEvent {

    /** Nombre del evento; también se usa como nombre del evento SSE. */
    String type();

    /** Payload serializado a JSON en el stream SSE. */
    Object data();

    /** Raid creada; el payload es la raid entera en su forma de cable. */
    record Created(RaidDetailView detail) implements RaidEvent {

        @Override
        public String type() {
            return "raid_created";
        }

        @Override
        public Object data() {
            return RaidSsePayload.from(detail);
        }
    }

    /** Cambio de confirmaciones: id de la raid y nuevo conteo de confirmados. */
    record AttendanceChanged(UUID raidId, int confirmedCount) implements RaidEvent {

        @Override
        public String type() {
            return "raid_attendance_changed";
        }

        /** Devuelve {@code this}: Jackson serializa raidId/confirmedCount. */
        @Override
        public Object data() {
            return this;
        }
    }

    /** Raid eliminada; payload con el id eliminado. */
    record Deleted(UUID raidId) implements RaidEvent {

        @Override
        public String type() {
            return "raid_deleted";
        }

        /** Devuelve {@code this}: Jackson serializa raidId. */
        @Override
        public Object data() {
            return this;
        }
    }

    static RaidEvent created(RaidDetailView detail) {
        return new Created(detail);
    }

    static RaidEvent attendanceChanged(UUID raidId, int confirmedCount) {
        return new AttendanceChanged(raidId, confirmedCount);
    }

    static RaidEvent deleted(UUID raidId) {
        return new Deleted(raidId);
    }
}
