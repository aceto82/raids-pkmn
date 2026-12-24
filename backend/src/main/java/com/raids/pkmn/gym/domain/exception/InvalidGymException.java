package com.raids.pkmn.gym.domain.exception;

/**
 * Excepción lanzada cuando los datos de un gimnasio incumplen sus invariantes de
 * dominio (campos obligatorios ausentes o demasiado largos, coordenadas fuera de
 * rango o no finitas, estado ausente) (change add-domain-invariants-raid-gym). El
 * {@code GlobalExceptionHandler} la traduce a HTTP 400 con su mensaje.
 */
public class InvalidGymException extends RuntimeException {

    public InvalidGymException(String message) {
        super(message);
    }
}
