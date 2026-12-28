package com.raids.pkmn.user.adapter.in.web;

import com.raids.pkmn.user.domain.Team;

/**
 * Respuesta del perfil del usuario autenticado (change add-user-profile).
 * {@code team} se serializa en minúsculas ({@code red}, {@code yellow},
 * {@code blue}) vía {@link Team#getValue()}; {@code null} en cualquier campo
 * indica "sin definir".
 */
public record UserProfileResponse(String preferredCity, Team team) {
}