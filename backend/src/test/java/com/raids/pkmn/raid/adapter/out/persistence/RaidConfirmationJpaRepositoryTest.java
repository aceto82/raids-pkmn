package com.raids.pkmn.raid.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;

import com.raids.pkmn.gym.adapter.out.persistence.GymJpaRepository;
import com.raids.pkmn.level.adapter.out.persistence.LevelJpaRepository;
import com.raids.pkmn.raid.domain.Raid;
import com.raids.pkmn.raid.domain.RaidConfirmation;
import com.raids.pkmn.support.SharedPostgres;

/**
 * Tests de integración de {@link RaidConfirmationJpaRepository#insertIfAbsent} y
 * del borrado de confirmaciones por corte de retención
 * ({@link RaidConfirmationJpaRepository#deleteByRaidTimeBefore}, change
 * fix-cleanup-expired-unbounded-load) contra un PostgreSQL efímero
 * (change fix-confirm-race-condition, task 1.2):
 * el insert atómico {@code ON CONFLICT (raid_id, username) DO NOTHING} devuelve
 * 1 la primera vez y 0 si el usuario ya había confirmado, dejando una única fila.
 *
 * A diferencia del slice H2 de {@code RaidRepositoryTest}, este test corre sobre
 * la base real: H2 no soporta {@code ON CONFLICT}. Flyway aplica las migraciones
 * sobre el contenedor, {@code @Transactional} revierte cada caso y el gimnasio y
 * el nivel se toman del catálogo sembrado (mismo patrón que {@code RaidControllerTest}).
 */
@SpringBootTest(properties = {"pokemon.api.base-url=http://127.0.0.1:1", "pokemon.api.refresh-enabled=false"})
@Transactional
class RaidConfirmationJpaRepositoryTest {

    /** PostgreSQL efímero compartido (misma imagen que el stack de desarrollo). */
    @DynamicPropertySource
    static void datasourceProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", SharedPostgres.INSTANCE::getJdbcUrl);
        registry.add("spring.datasource.username", SharedPostgres.INSTANCE::getUsername);
        registry.add("spring.datasource.password", SharedPostgres.INSTANCE::getPassword);
    }

    @Autowired
    private RaidConfirmationJpaRepository confirmationRepository;

    @Autowired
    private RaidJpaRepository raidRepository;

    @Autowired
    private GymJpaRepository gymRepository;

    @Autowired
    private LevelJpaRepository levelRepository;

    @Test
    void insertIfAbsentInsertsFirstTimeAndDoesNothingOnConflict() {
        UUID gymId = gymRepository.findAll().get(0).getId();
        UUID levelId = levelRepository.findAll().get(0).getId();
        Raid raid = raidRepository.save(new Raid(UUID.randomUUID(), gymId, "owner", 150, "Mewtwo",
                List.of("psychic", "fighting"), false, true, levelId, "yellow", false, 1, 2,
                OffsetDateTime.now().plusHours(1), OffsetDateTime.now()));

        int first = confirmationRepository.insertIfAbsent(raid.getId(), "ana", OffsetDateTime.now());
        int second = confirmationRepository.insertIfAbsent(raid.getId(), "ana", OffsetDateTime.now());

        assertThat(first).isEqualTo(1);
        assertThat(second).isZero();
        assertThat(confirmationRepository.countByRaidId(raid.getId())).isEqualTo(1);
        assertThat(confirmationRepository.existsByRaidIdAndUsername(raid.getId(), "ana")).isTrue();
    }

    @Test
    void deleteByRaidTimeBeforeDeletesOnlyConfirmationsOfExpiredRaids() {
        UUID gymId = gymRepository.findAll().get(0).getId();
        UUID levelId = levelRepository.findAll().get(0).getId();
        Raid expired = raidRepository.save(new Raid(UUID.randomUUID(), gymId, "owner", 150, "Mewtwo",
                List.of("psychic", "fighting"), false, true, levelId, "yellow", false, 1, 2,
                OffsetDateTime.now().minusHours(25), OffsetDateTime.now()));
        Raid active = raidRepository.save(new Raid(UUID.randomUUID(), gymId, "owner", 150, "Mewtwo",
                List.of("psychic", "fighting"), false, true, levelId, "yellow", false, 1, 2,
                OffsetDateTime.now().plusHours(1), OffsetDateTime.now()));
        confirmationRepository.save(new RaidConfirmation(expired.getId(), "ana", OffsetDateTime.now()));
        confirmationRepository.save(new RaidConfirmation(expired.getId(), "luis", OffsetDateTime.now()));
        confirmationRepository.save(new RaidConfirmation(active.getId(), "pedro", OffsetDateTime.now()));

        long deleted = confirmationRepository.deleteByRaidTimeBefore(OffsetDateTime.now().minusHours(24));

        // Solo las confirmaciones de la raid expirada (más de 24 horas de ocurrida).
        assertThat(deleted).isEqualTo(2);
        assertThat(confirmationRepository.countByRaidId(active.getId())).isEqualTo(1);
        assertThat(confirmationRepository.countByRaidId(expired.getId())).isZero();
    }
}
