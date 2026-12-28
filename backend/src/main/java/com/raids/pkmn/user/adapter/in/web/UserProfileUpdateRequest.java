package com.raids.pkmn.user.adapter.in.web;

import jakarta.validation.constraints.Pattern;

/**
 * Cuerpo de la petición de actualización del perfil del usuario autenticado
 * (change add-user-profile). Es un reemplazo completo de los dos campos
 * opcionales: un campo omitido o enviado con {@code null} queda sin definir.
 *
 * {@code team} se restringe a los tres equipos de la cuenta principal en el
 * juego ({@code red}, {@code yellow}, {@code blue}), con la misma convención
 * que {@code gymColor} de raid (match completo, sensible a mayúsculas); un
 * valor distinto responde 400. La ciudad de preferencia no se valida en el
 * borde: la invariante (no en blanco y máximo 100 caracteres) vive en el
 * dominio y responde 400 vía {@code InvalidUserProfileException}.
 */
public record UserProfileUpdateRequest(
        String preferredCity,
        @Pattern(regexp = "red|yellow|blue") String team) {
}