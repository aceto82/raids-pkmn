package com.raids.pkmn.gym.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.raids.pkmn.gym.domain.GymStatus;
import com.raids.pkmn.support.DatabaseCleanerExtension;
import com.raids.pkmn.support.SharedPostgres;

/**
 * Verifica que la migración V6 (change gym-moderation-backend) deja el catálogo
 * precargado en estado ACTIVO tras aplicar todas las migraciones sobre
 * PostgreSQL real (Flyway, como en producción).
 */
@SpringBootTest(properties = {"pokemon.api.base-url=http://127.0.0.1:1", "pokemon.api.refresh-enabled=false"})
@ExtendWith(DatabaseCleanerExtension.class)
class GymMigrationTest {


    @DynamicPropertySource
    static void datasourceProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", SharedPostgres.INSTANCE::getJdbcUrl);
        registry.add("spring.datasource.username", SharedPostgres.INSTANCE::getUsername);
        registry.add("spring.datasource.password", SharedPostgres.INSTANCE::getPassword);
    }

    @Autowired
    private GymJpaRepository gymRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void catalogoPrecargadoQuedaActivoTrasLaMigracion() {
        assertThat(gymRepository.findAll()).isNotEmpty();
        assertThat(gymRepository.findAll()).allSatisfy(gym -> {
            assertThat(gym.getStatus()).isEqualTo(GymStatus.ACTIVO);
            assertThat(gym.getCreatedBy()).isNull();
        });
    }

    /**
     * Humo del limpiador de datos (change share-testcontainers-postgres-singleton):
     * una inserción por {@link JdbcTemplate} (igual que {@code GymControllerTest})
     * no queda residual tras el {@code @AfterEach}; la tabla {@code gym} vuelve a
     * contener solo el catálogo sembrado.
     */
    @Test
    void gymInsertadaPorJdbcNoQuedaResidualTrasElTest() {
        UUID gymId = UUID.randomUUID();
        jdbcTemplate.update(
                "INSERT INTO gym (id, name, address, city, latitude, longitude, status) "
                        + "VALUES (?, ?, ?, 'Barrancabermeja', ?, ?, 'PENDIENTE')",
                gymId, "Gym Humo", "Calle Humo", 7.06, -73.85);

        assertThat(gymRepository.findById(gymId)).isPresent();
    }
}
