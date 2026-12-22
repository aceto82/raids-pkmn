package com.raids.pkmn.gym.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.OffsetDateTime;
import java.util.UUID;

import org.junit.jupiter.api.Test;

class GymTest {

    private static final UUID ID = UUID.fromString("c6a9f5fa-86cd-56b4-948b-0daa8e106eee");

    @Test
    void gymPrecargadoEsActivoSinAutor() {
        Gym gym = new Gym(ID, "A M D I S", "Calle 54", "Barrancabermeja", 7.06, -73.83);
        assertEquals(GymStatus.ACTIVO, gym.getStatus());
        assertEquals(null, gym.getCreatedBy());
        assertEquals(null, gym.getCreatedAt());
    }

    @Test
    void gymCreadoPorUsuarioNacePendienteConAutorYFecha() {
        OffsetDateTime now = OffsetDateTime.parse("2026-12-22T10:00:00-05:00");
        Gym gym = new Gym(ID, "Nuevo", "Calle 1", "Bucaramanga", 7.1, -73.1,
                GymStatus.PENDIENTE, "usuario1", now);
        assertEquals(GymStatus.PENDIENTE, gym.getStatus());
        assertEquals("usuario1", gym.getCreatedBy());
        assertEquals(now, gym.getCreatedAt());
    }

    @Test
    void cambioDeEstadoYEdicionDeCampos() {
        Gym gym = new Gym(ID, "Nuevo", "Calle 1", "Bucaramanga", 7.1, -73.1,
                GymStatus.PENDIENTE, "usuario1", OffsetDateTime.now());
        gym.changeStatus(GymStatus.ACTIVO);
        gym.updateDetails("Corregido", "Calle 2", "Bucaramanga", 7.2, -73.2);
        assertEquals(GymStatus.ACTIVO, gym.getStatus());
        assertEquals("Corregido", gym.getName());
        assertEquals("Calle 2", gym.getAddress());
        assertEquals(7.2, gym.getLatitude());
        assertEquals(-73.2, gym.getLongitude());
    }
}
