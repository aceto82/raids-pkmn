package com.raids.pkmn.gym.domain;

import java.time.OffsetDateTime;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Entidad JPA de un gimnasio de Pokémon GO (change migrate-gyms-to-postgres).
 *
 * El identificador UUID lo asigna la migración Flyway de seed (valores fijos y
 * estables); la aplicación no escribe en la base de datos.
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

    @Column(name = "created_at")
    private OffsetDateTime createdAt;

    protected Gym() {
        // Requerido por JPA.
    }

    public Gym(UUID id, String name, String address, String city, double latitude, double longitude) {
        this(id, name, address, city, latitude, longitude, GymStatus.ACTIVO, null, null);
    }

    public Gym(UUID id, String name, String address, String city, double latitude, double longitude,
               GymStatus status, String createdBy, OffsetDateTime createdAt) {
        this.id = id;
        this.name = name;
        this.address = address;
        this.city = city;
        this.latitude = latitude;
        this.longitude = longitude;
        this.status = status;
        this.createdBy = createdBy;
        this.createdAt = createdAt;
    }

    public void changeStatus(GymStatus status) {
        this.status = status;
    }

    public void updateDetails(String name, String address, String city, double latitude, double longitude) {
        this.name = name;
        this.address = address;
        this.city = city;
        this.latitude = latitude;
        this.longitude = longitude;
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