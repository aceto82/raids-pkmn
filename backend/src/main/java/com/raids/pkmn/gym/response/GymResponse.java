package com.raids.pkmn.gym.response;

import com.raids.pkmn.gym.model.GpsCoordinates;
import com.raids.pkmn.gym.model.GymInfoRecord;

/**
 * Respuesta JSON de un gimnasio. Mapea {@link GymInfoRecord} sin envolverlo en el JSON.
 */
public record GymResponse(Long id, String name, String address, String city,
                          Integer raidLevel, GpsCoordinates coordinates) {

    public static GymResponse from(GymInfoRecord gym) {
        return new GymResponse(gym.id(), gym.name(), gym.address(), gym.city(),
                gym.raidLevel(), gym.coordinates());
    }
}
