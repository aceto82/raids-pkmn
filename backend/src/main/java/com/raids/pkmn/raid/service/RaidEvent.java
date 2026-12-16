package com.raids.pkmn.raid.service;

import java.util.UUID;

import com.raids.pkmn.raid.response.RaidResponse;

/**
 * Sobre de evento del stream SSE de raids (change add-raid-persistence-and-realtime).
 *
 * {@code type} identifica el evento ({@code raid_created},
 * {@code raid_attendance_changed}, {@code raid_deleted}) y también se usa como
 * nombre del evento SSE; {@code data} es el payload serializado a JSON.
 */
public record RaidEvent(String type, Object data) {

    /** Payload de raid_attendance_changed: id de la raid y nuevo conteo de confirmados. */
    public record AttendancePayload(UUID raidId, int confirmedCount) {
    }

    /** Payload de raid_deleted: id de la raid eliminada. */
    public record DeletedPayload(UUID raidId) {
    }

    public static RaidEvent created(RaidResponse raid) {
        return new RaidEvent("raid_created", raid);
    }

    public static RaidEvent attendanceChanged(UUID raidId, int confirmedCount) {
        return new RaidEvent("raid_attendance_changed", new AttendancePayload(raidId, confirmedCount));
    }

    public static RaidEvent deleted(UUID raidId) {
        return new RaidEvent("raid_deleted", new DeletedPayload(raidId));
    }
}