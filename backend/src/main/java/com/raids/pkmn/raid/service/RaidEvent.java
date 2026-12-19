package com.raids.pkmn.raid.service;

import java.util.UUID;

import com.raids.pkmn.raid.response.RaidResponse;

/**
 * Sobre de evento del stream SSE de raids (change add-raid-persistence-and-realtime;
 * sealed interface desde el change higiene-menores-backend).
 *
 * <p>Conjunto cerrado de tres eventos: {@link Created} ({@code raid_created}),
 * {@link AttendanceChanged} ({@code raid_attendance_changed}) y {@link Deleted}
 * ({@code raid_deleted}). El nombre de la variante es también el nombre del evento
 * SSE ({@link #type()}); {@link #data()} es el payload serializado a JSON.
 *
 * <p>El formato en el cable no cambia respecto al {@code record(String, Object)}
 * anterior: {@code AttendanceChanged} y {@code Deleted} devuelven {@code this} como
 * payload y Jackson serializa los componentes del record ({@code raidId},
 * {@code confirmedCount} / {@code raidId}); {@code type()} no es componente del
 * record y por tanto no se serializa.
 */
public sealed interface RaidEvent {

    /** Nombre del evento; también se usa como nombre del evento SSE. */
    String type();

    /** Payload serializado a JSON en el stream SSE. */
    Object data();

    /** Raid creada; el payload es la raid entera ({@link RaidResponse}). */
    record Created(RaidResponse raid) implements RaidEvent {

        @Override
        public String type() {
            return "raid_created";
        }

        @Override
        public Object data() {
            return raid;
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

    static RaidEvent created(RaidResponse raid) {
        return new Created(raid);
    }

    static RaidEvent attendanceChanged(UUID raidId, int confirmedCount) {
        return new AttendanceChanged(raidId, confirmedCount);
    }

    static RaidEvent deleted(UUID raidId) {
        return new Deleted(raidId);
    }
}