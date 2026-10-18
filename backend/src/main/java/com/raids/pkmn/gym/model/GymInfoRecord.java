package com.raids.pkmn.gym.model;

/**
 * Modelo de dominio de un gimnasio de Pokémon GO.
 */
public record GymInfoRecord(Long id, String name, String address, String city,
                            Integer raidLevel, GpsCoordinates coordinates) {
}
