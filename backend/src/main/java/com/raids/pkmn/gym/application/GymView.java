package com.raids.pkmn.gym.application;

import java.util.UUID;

import com.raids.pkmn.gym.domain.GpsCoordinates;

/**
 * Vista de aplicación de un gimnasio: única forma con la que el caso de uso
 * expone un gimnasio, tanto en el listado como en el detalle (ambos tienen el
 * mismo shape). No conoce tipos de Spring Data, JPA ni web.
 */
public record GymView(
        UUID id,
        String name,
        String address,
        String city,
        GpsCoordinates coordinates) {
}
