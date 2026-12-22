package com.raids.pkmn.gym.adapter.in.web;

import java.time.OffsetDateTime;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.raids.pkmn.gym.domain.GpsCoordinates;
import com.raids.pkmn.gym.domain.GymStatus;

/**
 * Respuesta JSON de un gimnasio.
 *
 * {@code distanceKm} solo se incluye cuando el gimnasio proviene de un
 * listado filtrado por cercanía (distancia Haversine al punto del filtro,
 * 1 decimal); sin filtro el campo se omite.
 */
public record GymResponse(UUID id, String name, String address, String city,
                          GpsCoordinates coordinates,
                          @JsonInclude(JsonInclude.Include.NON_NULL) Double distanceKm,
                          GymStatus status,
                          String createdBy,
                          OffsetDateTime createdAt) {
}
