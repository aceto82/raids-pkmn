package com.raids.pkmn.raid.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.TestPropertySource;

import com.raids.pkmn.gym.domain.Gym;
import com.raids.pkmn.gym.adapter.out.persistence.GymJpaRepository;
import com.raids.pkmn.level.domain.Level;
import com.raids.pkmn.level.adapter.out.persistence.LevelJpaRepository;
import com.raids.pkmn.raid.domain.Raid;
import com.raids.pkmn.raid.domain.RaidConfirmation;

/**
 * Tests de integración de los repositorios de raids y confirmaciones
 * (change add-raid-persistence-and-realtime, tasks 1.2 y 2.5).
 *
 * Usa la base embebida H2 (@DataJpaTest): Hibernate crea el esquema desde las
 * entidades y Flyway queda deshabilitado en el corte.
 */
@DataJpaTest
@TestPropertySource(properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
})
class RaidRepositoryTest {

    @Autowired
    private RaidJpaRepository raidRepository;

    @Autowired
    private RaidConfirmationJpaRepository confirmationRepository;

    @Autowired
    private GymJpaRepository gymRepository;

    @Autowired
    private LevelJpaRepository levelRepository;

    @Autowired
    private EntityManager entityManager;

    private UUID gymId;
    private UUID levelId;

    @BeforeEach
    void setUp() {
        confirmationRepository.deleteAll();
        raidRepository.deleteAll();
        gymId = gymRepository.save(new Gym(UUID.randomUUID(), "Gym Test", "Calle 1", "Barrancabermeja", 7.06, -73.85)).getId();
        levelId = levelRepository.save(new Level(UUID.randomUUID(), "Nivel 5", "icono", "A", 5)).getId();
    }

    private Raid raid(String raidTimeIso) {
        return new Raid(UUID.randomUUID(), gymId, "creator", 150, "Mewtwo", List.of("psychic", "fighting"),
                false, true, levelId, "yellow", false, 1, 3,
                OffsetDateTime.parse(raidTimeIso), OffsetDateTime.now());
    }

    @Test
    void persistsAndReadsRaidWithAllFields() {
        Raid saved = raidRepository.save(raid("2026-06-27T15:30:00-05:00"));

        Raid found = raidRepository.findById(saved.getId()).orElseThrow();
        assertThat(found.getGymId()).isEqualTo(gymId);
        assertThat(found.getCreatedBy()).isEqualTo("creator");
        assertThat(found.getBossId()).isEqualTo(150);
        assertThat(found.getBossName()).isEqualTo("Mewtwo");
        assertThat(found.getBossTypes()).containsExactly("psychic", "fighting");
        assertThat(found.isBossDark()).isTrue();
        assertThat(found.isBossShiny()).isFalse();
        assertThat(found.getLevelId()).isEqualTo(levelId);
        assertThat(found.getGymColor()).isEqualTo("yellow");
        assertThat(found.isWeatherBoosted()).isFalse();
        assertThat(found.getRound()).isEqualTo(1);
        assertThat(found.getInitialConfirmed()).isEqualTo(3);
        assertThat(found.getRaidTime()).isEqualTo(OffsetDateTime.parse("2026-06-27T15:30:00-05:00"));
    }

    @Test
    void findByRaidTimeAfterReturnsOnlyRaidsInsideTheWindow() {
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        // Activa: hora dentro de los próximos minutos y hace menos de 20 minutos.
        raidRepository.save(raid(now.plusMinutes(30).toString()));
        raidRepository.save(raid(now.minusMinutes(10).toString()));
        // Inactiva: hace más de 20 minutos.
        raidRepository.save(raid(now.minusMinutes(21).toString()));

        Page<Raid> active = raidRepository.findByRaidTimeAfter(now.minusMinutes(20), PageRequest.of(0, 10));

        assertThat(active.getTotalElements()).isEqualTo(2);
        assertThat(active.getContent())
                .allSatisfy(r -> assertThat(r.getRaidTime()).isAfter(now.minusMinutes(20)));
    }

    @Test
    void findAllByRaidTimeAfterAndGymIdInReturnsActiveRaidsOfTheGivenGymsOnly() {
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        UUID otherGymId = gymRepository
                .save(new Gym(UUID.randomUUID(), "Otro Gym", "Calle 2", "Barrancabermeja", 7.07, -73.86))
                .getId();
        Raid ofGivenGym = raidRepository.save(raid(now.plusMinutes(30).toString()));
        Raid ofOtherGym = raidRepository.save(new Raid(UUID.randomUUID(), otherGymId, "creator", 150,
                "Mewtwo", List.of("psychic", "fighting"), false, true, levelId, "yellow", false, 1, 3,
                now.plusMinutes(30), OffsetDateTime.now()));
        Raid expired = raidRepository.save(raid(now.minusMinutes(21).toString()));

        List<Raid> found = raidRepository.findAllByRaidTimeAfterAndGymIdIn(
                now.minusMinutes(20), List.of(gymId));

        assertThat(found).extracting(Raid::getId).containsExactly(ofGivenGym.getId());
        assertThat(found).doesNotContain(ofOtherGym, expired);
    }

    @Test
    void findByRaidTimeAfterIsOrderedByRaidTimeAscAndPaginates() {
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        // Tres raids activas con horas establecidas distintas: +60, +30 y +10 minutos.
        raidRepository.save(raid(now.plusMinutes(60).toString()));
        raidRepository.save(raid(now.plusMinutes(30).toString()));
        raidRepository.save(raid(now.plusMinutes(10).toString()));

        Page<Raid> firstPage = raidRepository.findByRaidTimeAfter(now.minusMinutes(20), PageRequest.of(0, 2));

        assertThat(firstPage.getTotalElements()).isEqualTo(3);
        assertThat(firstPage.getTotalPages()).isEqualTo(2);
        assertThat(firstPage.getContent()).hasSize(2);
        // Orden ascendente por raid_time: la más próxima primero.
        assertThat(firstPage.getContent().get(0).getRaidTime())
                .isBefore(firstPage.getContent().get(1).getRaidTime());

        Page<Raid> secondPage = raidRepository.findByRaidTimeAfter(now.minusMinutes(20), PageRequest.of(1, 2));

        assertThat(secondPage.getContent()).hasSize(1);
        assertThat(secondPage.getContent().get(0).getRaidTime())
                .isAfter(firstPage.getContent().get(1).getRaidTime());
    }

    @Test
    void confirmationsAreUniquePerUserAndRaid() {
        Raid saved = raidRepository.save(raid(OffsetDateTime.now().plusHours(1).toString()));

        confirmationRepository.save(new RaidConfirmation(saved.getId(), "ana", OffsetDateTime.now()));
        confirmationRepository.save(new RaidConfirmation(saved.getId(), "luis", OffsetDateTime.now()));

        assertThat(confirmationRepository.findByRaidIdIn(List.of(saved.getId()))).hasSize(2);
        assertThat(confirmationRepository.existsByRaidIdAndUsername(saved.getId(), "ana")).isTrue();
        assertThat(confirmationRepository.existsByRaidIdAndUsername(saved.getId(), "pedro")).isFalse();
        assertThat(confirmationRepository.findByRaidIdInAndUsername(List.of(saved.getId()), "ana"))
                .extracting(RaidConfirmation::getUsername)
                .containsExactly("ana");
    }

    @Test
    void deleteByRaidIdAndUsernameRemovesOnlyThatUserConfirmation() {
        Raid saved = raidRepository.save(raid(OffsetDateTime.now().plusHours(1).toString()));
        confirmationRepository.save(new RaidConfirmation(saved.getId(), "ana", OffsetDateTime.now()));
        confirmationRepository.save(new RaidConfirmation(saved.getId(), "luis", OffsetDateTime.now()));

        long deleted = confirmationRepository.deleteByRaidIdAndUsername(saved.getId(), "ana");

        assertThat(deleted).isEqualTo(1);
        assertThat(confirmationRepository.findByRaidIdIn(List.of(saved.getId())))
                .extracting(RaidConfirmation::getUsername)
                .containsExactly("luis");
    }

    @Test
    void cleanupByCutoffDeletesOnlyExpiredRaidsAndTheirConfirmations() {
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        OffsetDateTime cutoff = now.minusHours(24);
        Raid active = raidRepository.save(raid(now.plusMinutes(30).toString()));
        Raid recentlyExpired = raidRepository.save(raid(now.minusMinutes(60).toString()));
        Raid olderThanDay = raidRepository.save(raid(now.minusHours(25).toString()));
        confirmationRepository.save(new RaidConfirmation(active.getId(), "ana", now));
        confirmationRepository.save(new RaidConfirmation(olderThanDay.getId(), "luis", now));
        confirmationRepository.save(new RaidConfirmation(olderThanDay.getId(), "pedro", now));

        // La limpieza borra primero las confirmaciones y después las raids,
        // todo filtrado por raid_time en la base de datos (change
        // fix-cleanup-expired-unbounded-load): la aplicación no materializa los ids.
        long deletedConfirmations = confirmationRepository.deleteByRaidTimeBefore(cutoff);
        long deletedRaids = raidRepository.deleteByRaidTimeBefore(cutoff);
        // El borrado por conjunto no pasa por el contexto de persistencia: se
        // depura para no leer entidades obsoletas del primer nivel.
        entityManager.clear();

        // Solo las raids con más de 24 horas de ocurrida y sus confirmaciones.
        assertThat(deletedConfirmations).isEqualTo(2);
        assertThat(deletedRaids).isEqualTo(1);
        assertThat(confirmationRepository.findByRaidIdIn(List.of(active.getId()))).hasSize(1);
        assertThat(confirmationRepository.findByRaidIdIn(List.of(olderThanDay.getId()))).isEmpty();
        assertThat(raidRepository.findById(active.getId())).isPresent();
        assertThat(raidRepository.findById(recentlyExpired.getId())).isPresent();
        assertThat(raidRepository.findById(olderThanDay.getId())).isEmpty();
    }
}