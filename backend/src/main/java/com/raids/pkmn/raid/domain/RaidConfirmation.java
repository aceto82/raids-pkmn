package com.raids.pkmn.raid.domain;

import java.time.OffsetDateTime;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

/**
 * Entidad JPA de la confirmación de asistencia a una raid (change
 * add-raid-persistence-and-realtime).
 *
 * La PK compuesta ({@code raid_id}, {@code username}) garantiza que un usuario
 * solo pueda confirmar una vez por raid; quitar la confirmación borra la fila.
 * Al eliminarse la raid, las confirmaciones caen por {@code ON DELETE CASCADE}.
 */
@Entity
@Table(name = "raid_confirmation")
@IdClass(RaidConfirmationId.class)
public class RaidConfirmation {

    @Id
    @Column(name = "raid_id", nullable = false, updatable = false)
    private UUID raidId;

    @Id
    @Column(name = "username", nullable = false, updatable = false, length = 255)
    private String username;

    @Column(name = "confirmed_at", nullable = false)
    private OffsetDateTime confirmedAt;

    protected RaidConfirmation() {
        // Requerido por JPA.
    }

    public RaidConfirmation(UUID raidId, String username, OffsetDateTime confirmedAt) {
        this.raidId = raidId;
        this.username = username;
        this.confirmedAt = confirmedAt;
    }

    public UUID getRaidId() {
        return raidId;
    }

    public String getUsername() {
        return username;
    }

    public OffsetDateTime getConfirmedAt() {
        return confirmedAt;
    }
}