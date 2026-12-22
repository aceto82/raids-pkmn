package com.raids.pkmn.gym.application;

/** Comando de aplicación para crear un gimnasio (nace {@code PENDIENTE}). */
public record CreateGymCommand(String name, String address, String city,
                               double latitude, double longitude) {
}
