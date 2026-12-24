package com.raids.pkmn.raid.domain;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import com.raids.pkmn.raid.domain.exception.InvalidRaidException;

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

    /** Máximo de tipos de jefe admitidos (espeja {@code @Size(max = 2)} del borde web). */
    private static final int MAX_BOSS_TYPES = 2;

    /** Longitud máxima del CSV de tipos (espeja {@code VARCHAR(100)} de persistencia). */
    private static final int MAX_BOSS_TYPES_CSV_LENGTH = 100;

    public Raid(UUID id, UUID gymId, String createdBy, int bossId, String bossName, List<String> bossTypes,
                boolean bossShiny, boolean bossDark, UUID levelId, String gymColor, boolean weatherBoosted,
                int round, int initialConfirmed, OffsetDateTime raidTime, OffsetDateTime createdAt) {
        requireId(id, "El identificador de la raid es obligatorio");
        requireId(gymId, "El gimnasio de la raid es obligatorio");
        requireId(levelId, "El nivel de la raid es obligatorio");
        if (isBlank(createdBy)) {
            throw new InvalidRaidException("El usuario que publica la raid es obligatorio");
        }
        if (createdBy.length() > 255) {
            throw new InvalidRaidException("El usuario que publica la raid no puede superar 255 caracteres");
        }
        if (bossId <= 0) {
            throw new InvalidRaidException("El identificador del jefe debe ser positivo");
        }
        if (isBlank(bossName)) {
            throw new InvalidRaidException("El nombre del jefe es obligatorio");
        }
        if (bossName.trim().length() > 255) {
            throw new InvalidRaidException("El nombre del jefe no puede superar 255 caracteres");
        }
        if (!GymColors.isAllowed(gymColor)) {
            throw new InvalidRaidException("El color del gimnasio debe ser blue, red, yellow o white");
        }
        if (round < 1 || round > 6) {
            throw new InvalidRaidException("La ronda debe estar entre 1 y 6");
        }
        if (initialConfirmed < 1 || initialConfirmed > 20) {
            throw new InvalidRaidException("Los confirmados iniciales deben estar entre 1 y 20");
        }
        if (raidTime == null) {
            throw new InvalidRaidException("La hora de la raid es obligatoria");
        }
        if (createdAt == null) {
            throw new InvalidRaidException("La fecha de creación de la raid es obligatoria");
        }
        this.id = id;
        this.gymId = gymId;
        this.createdBy = createdBy.trim();
        this.bossId = bossId;
        this.bossName = bossName.trim();
        this.bossTypes = normalizeBossTypes(bossTypes);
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

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static void requireId(UUID value, String message) {
        if (value == null) {
            throw new InvalidRaidException(message);
        }
    }

    /**
     * Normaliza los tipos del jefe a su forma CSV persistida: recorta espacios,
     * descarta duplicados preservando el orden y rechaza elementos nulos, en
     * blanco, con comas, más de {@value #MAX_BOSS_TYPES} tipos o un CSV que
     * supere {@value #MAX_BOSS_TYPES_CSV_LENGTH} caracteres.
     */
    private static String normalizeBossTypes(List<String> bossTypes) {
        if (bossTypes == null || bossTypes.isEmpty()) {
            return "";
        }
        Set<String> normalized = new LinkedHashSet<>();
        for (String raw : bossTypes) {
            if (isBlank(raw)) {
                throw new InvalidRaidException("Los tipos del jefe no pueden estar en blanco");
            }
            String type = raw.trim();
            if (type.contains(",")) {
                throw new InvalidRaidException("Los tipos del jefe no pueden contener comas");
            }
            normalized.add(type);
        }
        if (normalized.size() > MAX_BOSS_TYPES) {
            throw new InvalidRaidException("La raid admite como máximo 2 tipos de jefe");
        }
        List<String> types = new ArrayList<>(normalized);
        String csv = String.join(",", types);
        if (csv.length() > MAX_BOSS_TYPES_CSV_LENGTH) {
            throw new InvalidRaidException("Los tipos del jefe no pueden superar 100 caracteres");
        }
        return csv;
    }

    /** Colores de gimnasio del juego admitidos (espeja el patrón del borde web). */
    private static final class GymColors {
        private static final Set<String> ALLOWED = Set.of("blue", "red", "yellow", "white");

        private static boolean isAllowed(String color) {
            return color != null && ALLOWED.contains(color);
        }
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

    /**
     * Tipos del jefe desagregados del CSV persistido (inverso de
     * {@link #normalizeBossTypes}): nulo o en blanco produce lista vacía, y
     * cada elemento se recorta y se descartan los vacíos.
     */
    public List<String> getBossTypes() {
        if (bossTypes == null || bossTypes.isBlank()) {
            return List.of();
        }
        return Arrays.stream(bossTypes.split(","))
                .map(String::trim)
                .filter(type -> !type.isEmpty())
                .toList();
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