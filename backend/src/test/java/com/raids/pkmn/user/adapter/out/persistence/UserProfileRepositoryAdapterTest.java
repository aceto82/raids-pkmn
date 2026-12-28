package com.raids.pkmn.user.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.OffsetDateTime;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import jakarta.persistence.EntityManager;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.raids.pkmn.support.SharedPostgres;
import com.raids.pkmn.user.application.port.out.UserProfileRepository;
import com.raids.pkmn.user.domain.Team;
import com.raids.pkmn.user.domain.UserProfile;

/**
 * Tests de integración del repositorio y adapter del perfil de usuario
 * (change add-user-profile): guardado y recuperación por el {@code sub} de
 * Keycloak, upsert sobre la misma cuenta y persistencia del equipo como
 * {@code STRING}. Corre sobre PostgreSQL real (Testcontainers compartido,
 * mismo contenedor que el resto de la suite) con el esquema de las migraciones
 * Flyway, incluida la V8 de {@code user_profile}.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class UserProfileRepositoryAdapterTest {

    private static final String SUBJECT = "a1b2c3d4-e5f6-7890-abcd-ef1234567890";

    @DynamicPropertySource
    static void datasourceProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", SharedPostgres.INSTANCE::getJdbcUrl);
        registry.add("spring.datasource.username", SharedPostgres.INSTANCE::getUsername);
        registry.add("spring.datasource.password", SharedPostgres.INSTANCE::getPassword);
    }

    @Autowired
    private UserProfileJpaRepository userProfileJpaRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private EntityManager entityManager;

    /** El adapter (puerto de salida) sobre el repositorio Spring Data. */
    private UserProfileRepository repository() {
        return new UserProfileRepositoryAdapter(userProfileJpaRepository);
    }

    /** Instante fijo con precisión de microsegundos (TIMESTAMPTZ de PostgreSQL). */
    private static final OffsetDateTime NOW = OffsetDateTime.parse("2026-12-27T10:00:00-05:00");

    @Test
    void guardarYRecuperarPorKeycloakSubject() {
        UserProfile saved = repository().save(new UserProfile(SUBJECT, "Bucaramanga", Team.RED, NOW));

        UserProfile found = repository().findByKeycloakSubject(SUBJECT).orElseThrow();

        assertThat(found.getKeycloakSubject()).isEqualTo(saved.getKeycloakSubject());
        assertThat(found.getPreferredCity()).isEqualTo("Bucaramanga");
        assertThat(found.getTeam()).isEqualTo(Team.RED);
        assertThat(found.getUpdatedAt()).isEqualTo(NOW);
    }

    @Test
    void subjectDesconocidoDevuelveVacio() {
        assertThat(repository().findByKeycloakSubject("otro-subject")).isEmpty();
    }

    @Test
    void upsertSobreLaMismaCuentaActualizaSinDuplicar() {
        repository().save(new UserProfile(SUBJECT, "Bucaramanga", Team.RED, NOW));
        UserProfile updated = repository().save(new UserProfile(SUBJECT, "Medellín", Team.BLUE,
                NOW.plusHours(1)));
        entityManager.flush();

        assertThat(updated.getPreferredCity()).isEqualTo("Medellín");
        assertThat(updated.getTeam()).isEqualTo(Team.BLUE);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM user_profile WHERE keycloak_subject = ?",
                Integer.class, SUBJECT)).isEqualTo(1);
    }

    @Test
    void teamSePersisteComoStringDelEnum() {
        repository().save(new UserProfile(SUBJECT, null, Team.YELLOW, NOW));
        entityManager.flush();

        assertThat(jdbcTemplate.queryForObject(
                "SELECT team FROM user_profile WHERE keycloak_subject = ?",
                String.class, SUBJECT)).isEqualTo("YELLOW");
    }
}
