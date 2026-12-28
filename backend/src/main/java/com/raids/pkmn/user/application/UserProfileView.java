package com.raids.pkmn.user.application;

import com.raids.pkmn.user.domain.Team;

/**
 * Vista de aplicación del perfil del usuario autenticado (change
 * add-user-profile). Sin registro persistido, los casos de uso devuelven una
 * vista vacía (campos {@code null} = sin definir) en lugar de fallar.
 */
public record UserProfileView(String preferredCity, Team team) {
}
