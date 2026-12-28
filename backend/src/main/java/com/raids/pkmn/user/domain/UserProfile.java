package com.raids.pkmn.user.domain;

import java.time.OffsetDateTime;

import com.raids.pkmn.user.domain.exception.InvalidUserProfileException;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Entidad JPA del perfil opcional del usuario autenticado
 * (change add-user-profile).
 *
 * La clave primaria es el {@code sub} de Keycloak (identificador inmutable de
 * la cuenta), no el {@code preferred_username}, que puede cambiar. La ciudad
 * de preferencia y el equipo son opcionales: {@code null} = sin definir. La
 * ciudad, si está presente, no puede estar en blanco ni exceder 100
 * caracteres; la validación vive en el dominio (agregado), no en los
 * servicios.
 */
@Entity
@Table(name = "user_profile")
public class UserProfile {

    /** Longitud máxima de la ciudad de preferencia (misma convención que {@code gym.city}). */
    public static final int MAX_CITY_LENGTH = 100;

    /** {@code sub} de Keycloak: identificador inmutable de la cuenta. */
    @Id
    @Column(name = "keycloak_subject", nullable = false, updatable = false)
    private String keycloakSubject;

    /** Ciudad de preferencia; {@code null} = sin definir. */
    @Column(name = "preferred_city", length = MAX_CITY_LENGTH)
    private String preferredCity;

    /** Equipo de la cuenta principal; {@code null} = sin definir. */
    @Enumerated(EnumType.STRING)
    @Column(name = "team", length = 10)
    private Team team;

    /** Instante del último guardado del perfil. */
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    protected UserProfile() {
        // Requerido por JPA.
    }

    public UserProfile(String keycloakSubject, String preferredCity, Team team, OffsetDateTime updatedAt) {
        requireSubject(keycloakSubject);
        validateCity(preferredCity);
        requireTimestamp(updatedAt);
        this.keycloakSubject = keycloakSubject;
        this.preferredCity = normalizeCity(preferredCity);
        this.team = team;
        this.updatedAt = updatedAt;
    }

    /**
     * Reemplaza los valores opcionales del perfil (PATCH de reemplazo
     * completo): un valor {@code null} deja el campo sin definir.
     *
     * @throws InvalidUserProfileException si la ciudad está en blanco o excede la longitud máxima.
     */
    public void update(String preferredCity, Team team, OffsetDateTime updatedAt) {
        validateCity(preferredCity);
        requireTimestamp(updatedAt);
        this.preferredCity = normalizeCity(preferredCity);
        this.team = team;
        this.updatedAt = updatedAt;
    }

    public String getKeycloakSubject() {
        return keycloakSubject;
    }

    public String getPreferredCity() {
        return preferredCity;
    }

    public Team getTeam() {
        return team;
    }

    public OffsetDateTime getUpdatedAt() {
        return updatedAt;
    }

    private static void requireSubject(String keycloakSubject) {
        if (keycloakSubject == null || keycloakSubject.isBlank()) {
            throw new InvalidUserProfileException("El identificador de la cuenta de Keycloak es obligatorio");
        }
    }

    private static void requireTimestamp(OffsetDateTime updatedAt) {
        if (updatedAt == null) {
            throw new InvalidUserProfileException("La fecha de actualización del perfil es obligatoria");
        }
    }

    private static void validateCity(String preferredCity) {
        if (preferredCity == null) {
            return;
        }
        if (preferredCity.isBlank()) {
            throw new InvalidUserProfileException("La ciudad de preferencia no puede estar en blanco");
        }
        if (preferredCity.length() > MAX_CITY_LENGTH) {
            throw new InvalidUserProfileException(
                    "La ciudad de preferencia no puede exceder " + MAX_CITY_LENGTH + " caracteres");
        }
    }

    private static String normalizeCity(String preferredCity) {
        return preferredCity == null ? null : preferredCity.trim();
    }
}
