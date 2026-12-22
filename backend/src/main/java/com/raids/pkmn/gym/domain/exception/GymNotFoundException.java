package com.raids.pkmn.gym.domain.exception;

import java.util.UUID;

/**
 * Excepción lanzada cuando un gimnasio no existe.
 */
public class GymNotFoundException extends RuntimeException {

    public GymNotFoundException(UUID id) {
        super("No se encontró el gimnasio con id " + id);
    }
}