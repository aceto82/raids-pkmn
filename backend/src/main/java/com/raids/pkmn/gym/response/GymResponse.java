package com.raids.pkmn.gym.response;

import java.util.UUID;

import com.raids.pkmn.gym.entity.Gym;
import com.raids.pkmn.gym.model.GpsCoordinates;

/**
 * Respuesta JSON de un gimnasio. Mapea la entidad {@link Gym} sin envolverla en el JSON.
 */
public record GymResponse(UUID id, String name, String address, String city,
                          GpsCoordinates coordinates) {

    public static GymResponse from(Gym gym) {
        return new GymResponse(gym.getId(), gym.getName(), gym.getAddress(), gym.getCity(),
                new GpsCoordinates(gym.getLatitude(), gym.getLongitude()));
    }
}