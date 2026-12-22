package com.raids.pkmn.raid.domain;

import java.time.OffsetDateTime;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Entidad JPA de una raid convocada (change add-raid-persistence-and-realtime).
 *
 * El identificador UUID lo asigna la aplicación al publicarla. {@code raidTime} se
 * interpreta como instante absoluto (TIMESTAMPTZ): el frontend envía la hora en
 * ISO-8601 con el offset de la zona horaria del cliente y el backend valida y
 * gobierna el ciclo de vida contra su propio reloj.
 */
@Entity
@Table(name = "raid")
public class Raid {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "gym_id", nullable = false)
    private UUID gymId;

    /** preferred_username del usuario de Keycloak que publicó la raid. */
    @Column(name = "created_by", nullable = false)
    private String createdBy;

    @Column(name = "boss_id", nullable = false)
    private int bossId;

    @Column(name = "boss_name", nullable = false)
    private String bossName;

    /** Tipos del jefe como CSV (p. ej. "fire,flying"). */
    @Column(name = "boss_types", nullable = false, length = 100)
    private String bossTypes;

    @Column(name = "boss_shiny", nullable = false)
    private boolean bossShiny;

    @Column(name = "boss_dark", nullable = false)
    private boolean bossDark;

    @Column(name = "nivel_id", nullable = false)
    private UUID levelId;

    @Column(name = "gym_color", nullable = false, length = 10)
    private String gymColor;

    @Column(name = "weather_boosted", nullable = false)
    private boolean weatherBoosted;

    @Column(name = "round", nullable = false)
    private int round;

    /** Confirmados registrados al publicar; las confirmaciones en la app se suman encima. */
    @Column(name = "initial_confirmed", nullable = false)
    private int initialConfirmed;

    @Column(name = "raid_time", nullable = false)
    private OffsetDateTime raidTime;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    protected Raid() {
        // Requerido por JPA.
    }

    public Raid(UUID id, UUID gymId, String createdBy, int bossId, String bossName, String bossTypes,
                boolean bossShiny, boolean bossDark, UUID levelId, String gymColor, boolean weatherBoosted,
                int round, int initialConfirmed, OffsetDateTime raidTime, OffsetDateTime createdAt) {
        this.id = id;
        this.gymId = gymId;
        this.createdBy = createdBy;
        this.bossId = bossId;
        this.bossName = bossName;
        this.bossTypes = bossTypes;
        this.bossShiny = bossShiny;
        this.bossDark = bossDark;
        this.levelId = levelId;
        this.gymColor = gymColor;
        this.weatherBoosted = weatherBoosted;
        this.round = round;
        this.initialConfirmed = initialConfirmed;
        this.raidTime = raidTime;
        this.createdAt = createdAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getGymId() {
        return gymId;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public int getBossId() {
        return bossId;
    }

    public String getBossName() {
        return bossName;
    }

    public String getBossTypes() {
        return bossTypes;
    }

    public boolean isBossShiny() {
        return bossShiny;
    }

    public boolean isBossDark() {
        return bossDark;
    }

    public UUID getLevelId() {
        return levelId;
    }

    public String getGymColor() {
        return gymColor;
    }

    public boolean isWeatherBoosted() {
        return weatherBoosted;
    }

    public int getRound() {
        return round;
    }

    public int getInitialConfirmed() {
        return initialConfirmed;
    }

    public OffsetDateTime getRaidTime() {
        return raidTime;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    /** Indica si la raid sigue activa en el instante {@code now} (ventana de {@link RaidSchedule}). */
    public boolean isActive(OffsetDateTime now) {
        return RaidSchedule.isActive(raidTime, now);
    }

    /** Indica si la raid ya superó la retención y debe eliminarse (ventana de {@link RaidSchedule}). */
    public boolean isExpired(OffsetDateTime now) {
        return raidTime.isBefore(now.minus(RaidSchedule.RETENTION));
    }

    /** Indica si el usuario dado es el creador de la raid (único que puede eliminarla). */
    public boolean canBeDeletedBy(String username) {
        return username != null && username.equals(createdBy);
    }
}