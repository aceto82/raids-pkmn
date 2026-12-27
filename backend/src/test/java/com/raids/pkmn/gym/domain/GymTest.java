package com.raids.pkmn.gym.domain;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.time.OffsetDateTime;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.raids.pkmn.gym.domain.exception.InvalidGymException;

class GymTest {

    private static final UUID ID = UUID.fromString("c6a9f5fa-86cd-56b4-948b-0daa8e106eee");

    @Test
    void gymPrecargadoEsActivoSinAutor() {
        Gym gym = new Gym(ID, "A M D I S", "Calle 54", "Barrancabermeja", 7.06, -73.83);
        assertEquals(GymStatus.ACTIVO, gym.getStatus());
        assertEquals(null, gym.getCreatedBy());
        // La fecha de creación ya no puede ser nula (cambio gym-created-at-not-null).
        assertNotNull(gym.getCreatedAt());
    }

    @Test
    void gymSinFechaDeCreacionEsRechazado() {
        assertThatThrownBy(() -> new Gym(ID, "Nuevo", "Calle 1", "Bucaramanga", 7.1, -73.1,
                GymStatus.ACTIVO, "usuario1", null))
                .isInstanceOf(InvalidGymException.class)
                .hasMessageContaining("fecha de creación");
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
    @Test
    void identificadorNuloSeRechaza() {
        assertThatThrownBy(() -> new Gym(null, "Nuevo", "Calle 1", "Bucaramanga", 7.1, -73.1))
                .isInstanceOf(InvalidGymException.class)
                .hasMessageContaining("identificador");
    }

    @Test
    void textosObligatoriosEnBlancoOSobreElLimiteSeRechazan() {
        assertThatThrownBy(() -> new Gym(ID, " ", "Calle 1", "Bucaramanga", 7.1, -73.1))
                .isInstanceOf(InvalidGymException.class)
                .hasMessageContaining("nombre");
        assertThatThrownBy(() -> new Gym(ID, "Nuevo", null, "Bucaramanga", 7.1, -73.1))
                .isInstanceOf(InvalidGymException.class)
                .hasMessageContaining("dirección");
        assertThatThrownBy(() -> new Gym(ID, "Nuevo", "Calle 1", "", 7.1, -73.1))
                .isInstanceOf(InvalidGymException.class)
                .hasMessageContaining("ciudad");
        assertThatThrownBy(() -> new Gym(ID, "n".repeat(256), "Calle 1", "Bucaramanga", 7.1, -73.1))
                .isInstanceOf(InvalidGymException.class)
                .hasMessageContaining("255");
        assertThatThrownBy(() -> new Gym(ID, "Nuevo", "Calle 1", "c".repeat(101), 7.1, -73.1))
                .isInstanceOf(InvalidGymException.class)
                .hasMessageContaining("100");
    }

    @Test
    void coordenadasFueraDeRangoONoFinitasSeRechazan() {
        assertThatThrownBy(() -> new Gym(ID, "Nuevo", "Calle 1", "Bucaramanga", 90.1, -73.1))
                .isInstanceOf(InvalidGymException.class)
                .hasMessageContaining("latitud");
        assertThatThrownBy(() -> new Gym(ID, "Nuevo", "Calle 1", "Bucaramanga", -90.1, -73.1))
                .isInstanceOf(InvalidGymException.class)
                .hasMessageContaining("latitud");
        assertThatThrownBy(() -> new Gym(ID, "Nuevo", "Calle 1", "Bucaramanga", 7.1, 180.1))
                .isInstanceOf(InvalidGymException.class)
                .hasMessageContaining("longitud");
        assertThatThrownBy(() -> new Gym(ID, "Nuevo", "Calle 1", "Bucaramanga", Double.NaN, -73.1))
                .isInstanceOf(InvalidGymException.class)
                .hasMessageContaining("latitud");
        assertThatThrownBy(() -> new Gym(ID, "Nuevo", "Calle 1", "Bucaramanga", 7.1, Double.POSITIVE_INFINITY))
                .isInstanceOf(InvalidGymException.class)
                .hasMessageContaining("longitud");
    }

    @Test
    void estadoNuloSeRechaza() {
        assertThatThrownBy(() -> new Gym(ID, "Nuevo", "Calle 1", "Bucaramanga", 7.1, -73.1, null, "usuario1", null))
                .isInstanceOf(InvalidGymException.class)
                .hasMessageContaining("estado");
    }

    @Test
    void textosSeRecortanAlAlmacenarse() {
        Gym gym = new Gym(ID, "  Nuevo  ", "  Calle 1  ", "  Bucaramanga  ", 7.1, -73.1);
        assertEquals("Nuevo", gym.getName());
        assertEquals("Calle 1", gym.getAddress());
        assertEquals("Bucaramanga", gym.getCity());
    }

    @Test
    void edicionInvalidaNoAlterElEstadoPrevio() {
        Gym gym = new Gym(ID, "Nuevo", "Calle 1", "Bucaramanga", 7.1, -73.1,
                GymStatus.PENDIENTE, "usuario1", OffsetDateTime.now());

        assertThatThrownBy(() -> gym.updateDetails(" ", "Calle 2", "Bucaramanga", 7.2, -73.2))
                .isInstanceOf(InvalidGymException.class);
        assertThatThrownBy(() -> gym.updateDetails("Corregido", "Calle 2", "Bucaramanga", 91, -73.2))
                .isInstanceOf(InvalidGymException.class);

        assertEquals("Nuevo", gym.getName());
        assertEquals("Calle 1", gym.getAddress());
        assertEquals(7.1, gym.getLatitude());
        assertEquals(GymStatus.PENDIENTE, gym.getStatus());
    }

    @Test
    void cambioDeEstadoNuloSeRechazaSinAlterarElEstado() {
        Gym gym = new Gym(ID, "Nuevo", "Calle 1", "Bucaramanga", 7.1, -73.1,
                GymStatus.PENDIENTE, "usuario1", OffsetDateTime.now());

        assertThatThrownBy(() -> gym.changeStatus(null))
                .isInstanceOf(InvalidGymException.class)
                .hasMessageContaining("estado");

        assertEquals(GymStatus.PENDIENTE, gym.getStatus());
    }
}