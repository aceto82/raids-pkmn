package com.raids.pkmn.raid.domain.exception;

/**
 * Excepción lanzada al intentar publicar una raid cuando el usuario ya alcanzó
 * el máximo de raids activas (change unify-naming-and-harden-raids). Se traduce
 * a 409 Conflict: el cuerpo de la petición es válido y el conflicto es de estado
 * del usuario, no de validación de campos.
 */
public class RaidLimitExceededException extends RuntimeException {

    public RaidLimitExceededException(int maxActiveRaids) {
        super("Alcanzaste el máximo de " + maxActiveRaids + " raids activas");
    }
}