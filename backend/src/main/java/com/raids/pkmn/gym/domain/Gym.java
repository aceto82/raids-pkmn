package com.raids.pkmn.gym.domain;

import java.time.OffsetDateTime;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import com.raids.pkmn.gym.domain.exception.InvalidGymException;

/**
 * Entidad JPA de un gimnasio de Pokémon GO (change migrate-gyms-to-postgres).
 *
 * Los gimnasios precargados obtienen su identificador UUID de la migración
 * Flyway de seed (valores fijos y estables) y nacen {@code ACTIVO}; los
 * gimnasios creados por usuarios reciben un UUID aleatorio y entran como
 * {@code PENDIENTE} hasta su moderación (change gym-moderation-backend).
 */
@Entity
@Table(name = "gym")
public class Gym {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "address", nullable = false)
    private String address;

    @Column(name = "city", nullable = false)
    private String city;

    @Column(name = "latitude", nullable = false)
    private double latitude;

    @Column(name = "longitude", nullable = false)
    private double longitude;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private GymStatus status;

    /** Usuario de Keycloak que creó el gimnasio; nulo en los precargados por migración. */
    @Column(name = "created_by")
    private String createdBy;

    /**
     * Fecha de creación; nunca nula. Los gimnasios creados por usuarios la
     * reciben del {@code Clock} del caso de uso y los precargados de la
     * migración del {@code DEFAULT now()} de la columna (cambio
     * gym-created-at-not-null).
     */
    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    protected Gym() {
        // Requerido por JPA.
    }

    public Gym(UUID id, String name, String address, String city, double latitude, double longitude) {
        this(id, name, address, city, latitude, longitude, GymStatus.ACTIVO, null, OffsetDateTime.now());
    }

    public Gym(UUID id, String name, String address, String city, double latitude, double longitude,
               GymStatus status, String createdBy, OffsetDateTime createdAt) {
        if (id == null) {
            throw new InvalidGymException("El identificador del gimnasio es obligatorio");
        }
        requireBoundedText(name, "El nombre del gimnasio es obligatorio", 255);
        requireBoundedText(address, "La dirección del gimnasio es obligatoria", 255);
        requireBoundedText(city, "La ciudad del gimnasio es obligatoria", 100);
        requireCoordinate(latitude, longitude);
        if (status == null) {
            throw new InvalidGymException("El estado del gimnasio es obligatorio");
        }
        if (createdAt == null) {
            throw new InvalidGymException("La fecha de creación del gimnasio es obligatoria");
        }
        this.id = id;
        this.name = name.trim();
        this.address = address.trim();
        this.city = city.trim();
        this.latitude = latitude;
        this.longitude = longitude;
        this.status = status;
        this.createdBy = createdBy;
        this.createdAt = createdAt;
    }

    public void changeStatus(GymStatus status) {
        if (status == null) {
            throw new InvalidGymException("El estado del gimnasio es obligatorio");
        }
        this.status = status;
    }

    public void updateDetails(String name, String address, String city, double latitude, double longitude) {
        requireBoundedText(name, "El nombre del gimnasio es obligatorio", 255);
        requireBoundedText(address, "La dirección del gimnasio es obligatoria", 255);
        requireBoundedText(city, "La ciudad del gimnasio es obligatoria", 100);
        requireCoordinate(latitude, longitude);
        this.name = name.trim();
        this.address = address.trim();
        this.city = city.trim();
        this.latitude = latitude;
        this.longitude = longitude;
    }

    /** Valida un texto obligatorio dentro de su límite de persistencia y lo deja sin espacios extremos. */
    private static void requireBoundedText(String value, String requiredMessage, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new InvalidGymException(requiredMessage);
        }
        if (value.trim().length() > maxLength) {
            throw new InvalidGymException(requiredMessage + " no puede superar " + maxLength + " caracteres");
        }
    }

    /** Valida coordenadas finitas dentro de los rangos geográficos (espeja el borde web). */
    private static void requireCoordinate(double latitude, double longitude) {
        if (!Double.isFinite(latitude) || latitude < -90 || latitude > 90) {
            throw new InvalidGymException("La latitud debe estar entre -90 y 90");
        }
        if (!Double.isFinite(longitude) || longitude < -180 || longitude > 180) {
            throw new InvalidGymException("La longitud debe estar entre -180 y 180");
        }
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getAddress() {
        return address;
    }

    public String getCity() {
        return city;
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public GymStatus getStatus() {
        return status;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }
}