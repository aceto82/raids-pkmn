package com.raids.pkmn.gym.response;

/**
 * Cuerpo JSON estándar de error.
 */
public record ErrorResponse(int status, String message) {
}
