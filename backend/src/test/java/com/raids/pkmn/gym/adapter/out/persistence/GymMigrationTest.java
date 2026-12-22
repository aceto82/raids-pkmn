package com.raids.pkmn.gym.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import com.raids.pkmn.gym.domain.GymStatus;

/**
 * Verifica que la migración V6 (change gym-moderation-backend) deja el catálogo
 * precargado en estado ACTIVO tras aplicar todas las migraciones sobre
 * PostgreSQL real (Flyway, como en producción).
 */
@SpringBootTest(properties = {"pokemon.api.base-url=http://127.0.0.1:1", "pokemon.api.refresh-on-startup=false"})
@Testcontainers
class GymMigrationTest {

    @Container
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18.0");

    @DynamicPropertySource
    static void datasourceProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Autowired
    private GymJpaRepository gymRepository;

    @Test
    void catalogoPrecargadoQuedaActivoTrasLaMigracion() {
        assertThat(gymRepository.findAll()).isNotEmpty();
        assertThat(gymRepository.findAll()).allSatisfy(gym -> {
            assertThat(gym.getStatus()).isEqualTo(GymStatus.ACTIVO);
            assertThat(gym.getCreatedBy()).isNull();
        });
    }
}
