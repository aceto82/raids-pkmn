package com.raids.pkmn.raid.entity;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

/**
 * Clave compuesta de {@link RaidConfirmation}: una confirmación por usuario y raid.
 */
public class RaidConfirmationId implements Serializable {

    private UUID raidId;
    private String username;

    public RaidConfirmationId() {
        // Requerido por JPA.
    }

    public RaidConfirmationId(UUID raidId, String username) {
        this.raidId = raidId;
        this.username = username;
    }

    public UUID getRaidId() {
        return raidId;
    }

    public String getUsername() {
        return username;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof RaidConfirmationId other)) {
            return false;
        }
        return Objects.equals(raidId, other.raidId) && Objects.equals(username, other.username);
    }

    @Override
    public int hashCode() {
        return Objects.hash(raidId, username);
    }
}