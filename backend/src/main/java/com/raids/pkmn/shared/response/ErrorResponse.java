package com.raids.pkmn.shared.response;

/**
 * Cuerpo JSON estándar de error de la API. Vive en el paquete compartido
 * (antes {@code com.raids.pkmn.gym.response}) porque lo usan todas las
 * features (change harden-pagination-and-exception-handling).
 */
public record ErrorResponse(int status, String message) {
}
