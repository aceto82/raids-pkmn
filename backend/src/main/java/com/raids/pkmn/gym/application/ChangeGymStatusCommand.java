package com.raids.pkmn.gym.application;

import com.raids.pkmn.gym.domain.GymStatus;

/** Comando de aplicación para cambiar el estado de un gimnasio (administración). */
public record ChangeGymStatusCommand(GymStatus status) {
}
