package com.raids.pkmn.gym.model;

public record GymInfoRecord(
    Long id,
    String name,
    String address,
    String city,
    Integer raidLevel,
    GpsCoordinates coordinates
) {}
