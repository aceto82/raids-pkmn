package com.raids.pkmn.gym.application;

/** Comando de aplicación para editar los campos de un gimnasio (administración). */
public record UpdateGymCommand(String name, String address, String city,
                               double latitude, double longitude) {
}
