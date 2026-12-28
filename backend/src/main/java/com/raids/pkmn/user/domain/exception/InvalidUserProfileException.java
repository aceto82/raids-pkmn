package com.raids.pkmn.user.domain.exception;

/**
 * Excepción lanzada cuando los datos del perfil de usuario incumplen sus
 * invariantes de dominio (ciudad presente en blanco o demasiado larga)
 * (change add-user-profile). El {@code GlobalExceptionHandler} la traduce a
 * HTTP 400 con su mensaje.
 */
public class InvalidUserProfileException extends RuntimeException {

    public InvalidUserProfileException(String message) {
        super(message);
    }
}
