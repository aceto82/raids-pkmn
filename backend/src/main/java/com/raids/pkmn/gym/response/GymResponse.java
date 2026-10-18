package com.raids.pkmn.gym.response;

import com.raids.pkmn.gym.model.GymInfoRecord;

public record GymResponse(
    Long id,
    String name,
    String address,
    String city,
    Integer raidLevel,
    Double latitude,
    Double longitude
) {
    public static GymResponse from(GymInfoRecord record) {
        return new GymResponse(
            record.id(),
            record.name(),
            record.address(),
            record.city(),
            record.raidLevel(),
            record.coordinates() != null ? record.coordinates().latitude() : null,
            record.coordinates() != null ? record.coordinates().longitude() : null
        );
    }
}
