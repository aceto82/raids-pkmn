package com.raids.pkmn.gym.exception;

/**
 * Excepción lanzada cuando un gimnasio no existe.
 */
public class GymNotFoundException extends RuntimeException {

    public GymNotFoundException(Long id) {
        super("No se encontró el gimnasio con id " + id);
    }
}
