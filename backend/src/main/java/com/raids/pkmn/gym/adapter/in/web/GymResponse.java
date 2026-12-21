package com.raids.pkmn.gym.adapter.in.web;

import java.util.UUID;

import com.raids.pkmn.gym.domain.GpsCoordinates;

/**
 * Respuesta JSON de un gimnasio.
 */
public record GymResponse(UUID id, String name, String address, String city,
                          GpsCoordinates coordinates) {
}
