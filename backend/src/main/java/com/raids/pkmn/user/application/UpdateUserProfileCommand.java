package com.raids.pkmn.user.application;

import com.raids.pkmn.user.domain.Team;

/**
 * Comando de aplicación para actualizar el perfil del usuario autenticado
 * (change add-user-profile). Reemplazo completo de los dos campos
 * opcionales: {@code null} deja el campo sin definir.
 */
public record UpdateUserProfileCommand(String preferredCity, Team team) {
}
