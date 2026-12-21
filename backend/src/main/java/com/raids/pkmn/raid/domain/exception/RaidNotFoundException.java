package com.raids.pkmn.raid.domain.exception;

import java.util.UUID;

/**
 * Excepción lanzada cuando una raid no existe o ya no está activa
 * (cambios 404: raid inexistente o inactiva).
 */
public class RaidNotFoundException extends RuntimeException {

    public RaidNotFoundException(UUID id) {
        super("No se encontró la raid con id " + id);
    }

    public RaidNotFoundException(String message) {
        super(message);
    }
}