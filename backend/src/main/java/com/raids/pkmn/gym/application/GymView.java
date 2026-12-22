package com.raids.pkmn.gym.application;

import java.time.OffsetDateTime;
import java.util.UUID;

import com.raids.pkmn.gym.domain.GpsCoordinates;
import com.raids.pkmn.gym.domain.GymStatus;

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
        GpsCoordinates coordinates,
        /** Distancia en km (1 decimal) desde el punto del filtro de cercanía;
         *  {@code null} cuando la vista no proviene de una búsqueda por radio. */
        Double distanceKm,
        GymStatus status,
        String createdBy,
        OffsetDateTime createdAt) {
}
