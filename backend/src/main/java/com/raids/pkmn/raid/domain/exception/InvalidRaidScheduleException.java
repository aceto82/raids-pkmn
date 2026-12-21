package com.raids.pkmn.raid.domain.exception;

/**
 * Excepción lanzada cuando la hora de una raid es inválida: obligatoria y ausente
 * o fuera de la ventana permitida (entre ahora y ahora+3h)
 * (change harden-pagination-and-exception-handling).
 */
public class InvalidRaidScheduleException extends RuntimeException {

    public InvalidRaidScheduleException(String message) {
        super(message);
    }
}
