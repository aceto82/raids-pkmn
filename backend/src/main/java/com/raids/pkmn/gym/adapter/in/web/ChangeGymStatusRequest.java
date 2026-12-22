package com.raids.pkmn.gym.adapter.in.web;

import jakarta.validation.constraints.NotNull;

import com.raids.pkmn.gym.domain.GymStatus;

/** Cuerpo de la petición de cambio de estado de un gimnasio (administración). */
public record ChangeGymStatusRequest(@NotNull GymStatus status) {
}
