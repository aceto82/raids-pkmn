package com.raids.pkmn.raid.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;

import com.raids.pkmn.gym.entity.Gym;
import com.raids.pkmn.gym.repository.GymJpaRepository;
import com.raids.pkmn.level.entity.Level;
import com.raids.pkmn.level.repository.LevelJpaRepository;
import com.raids.pkmn.pokemon.model.PokemonInfoRecord;
import com.raids.pkmn.pokemon.model.PokemonSprites;
import com.raids.pkmn.pokemon.repository.PokemonRepository;
import com.raids.pkmn.raid.entity.Raid;
import com.raids.pkmn.raid.entity.RaidConfirmation;
import com.raids.pkmn.raid.exception.InvalidRaidScheduleException;
import com.raids.pkmn.raid.exception.RaidLimitExceededException;
import com.raids.pkmn.raid.exception.RaidNotFoundException;
import com.raids.pkmn.raid.exception.UnknownGymException;
import com.raids.pkmn.raid.exception.UnknownLevelException;
import com.raids.pkmn.raid.repository.RaidConfirmationJpaRepository;
import com.raids.pkmn.raid.repository.RaidJpaRepository;
import com.raids.pkmn.raid.response.RaidPageResponse;
import com.raids.pkmn.raid.response.RaidResponse;
import com.raids.pkmn.raid.web.RaidCreateRequest;

/**
 * Tests unitarios de {@link RaidService} (change add-raid-persistence-and-realtime,
 * tasks 2.1, 2.3, 2.4 y 2.5): validación de horario, listado de activas,
 * confirmaciones idempotentes, borrado por el creador y limpieza de retención.
 *
 * Los eventos se verifican como publicación vía {@link ApplicationEventPublisher}
 * (change fix-sse-events-after-commit): {@code RaidEventListener} los difunde al
 * stream SSE tras el commit de la transacción.
 */
@ExtendWith(MockitoExtension.class)
class RaidServiceTest {

    private static final UUID GYM_ID = UUID.randomUUID();
    private static final UUID LEVEL_ID = UUID.randomUUID();
    private static final String USER = "ana";

    @Mock
    private RaidJpaRepository raidRepository;

    @Mock
    private RaidConfirmationJpaRepository confirmationRepository;

    @Mock
    private GymJpaRepository gymRepository;

    @Mock
    private LevelJpaRepository levelRepository;

    @Mock
    private PokemonRepository pokemonRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private RaidService raidService;

    private Gym gym() {
        return new Gym(GYM_ID, "Gym Centro", "Calle 10", "Barrancabermeja", 7.06, -73.85);
    }

    private Level level() {
        return new Level(LEVEL_ID, "Nivel 5", "icono", "A", 5);
    }

    private PokemonInfoRecord pokemon() {
        return new PokemonInfoRecord(150L, "mewtwo", List.of("psychic", "fighting"),
                "https://sprite/front.png", new PokemonSprites("https://sprite/front.png", "https://sprite/shiny.png"));
    }

    private Raid raid(UUID id, OffsetDateTime raidTime, String createdBy) {
        return new Raid(id, GYM_ID, createdBy, 150, "Mewtwo", "psychic,fighting",
                false, true, LEVEL_ID, "yellow", false, 1, 2, raidTime, OffsetDateTime.now());
    }

    private RaidCreateRequest request(OffsetDateTime raidTime) {
        return new RaidCreateRequest(GYM_ID, 150, "Mewtwo", List.of("psychic", "fighting"),
                false, true, LEVEL_ID, "yellow", false, 1, 2, raidTime);
    }

    private void stubSingleRaidLookups(Raid raid, long confirmationCount, boolean confirmedByMe) {
        when(gymRepository.findById(raid.getGymId())).thenReturn(Optional.of(gym()));
        when(levelRepository.findById(raid.getLevelId())).thenReturn(Optional.of(level()));
        when(pokemonRepository.findById((long) raid.getBossId())).thenReturn(Optional.of(pokemon()));
        when(confirmationRepository.countByRaidId(raid.getId())).thenReturn(confirmationCount);
        when(confirmationRepository.existsByRaidIdAndUsername(raid.getId(), USER)).thenReturn(confirmedByMe);
    }

    // --- 2.1 creación validada y listado ---

    @Test
    void createWithValidSchedulePersistsAndBroadcastsRaidCreated() {
        OffsetDateTime raidTime = OffsetDateTime.now().plusHours(1);
        Raid raid = raid(UUID.randomUUID(), raidTime, USER);
        when(gymRepository.existsById(GYM_ID)).thenReturn(true);
        when(levelRepository.existsById(LEVEL_ID)).thenReturn(true);
        when(raidRepository.save(any(Raid.class))).thenReturn(raid);
        stubSingleRaidLookups(raid, 0, false);

        RaidResponse response = raidService.create(request(raidTime), USER);

        assertThat(response.id()).isEqualTo(raid.getId());
        assertThat(response.gym().name()).isEqualTo("Gym Centro");
        assertThat(response.level().description()).isEqualTo("Nivel 5");
        assertThat(response.bossTypes()).containsExactly("psychic", "fighting");
        assertThat(response.sprites().frontDefault()).isEqualTo("https://sprite/front.png");
        assertThat(response.sprites().frontShiny()).isEqualTo("https://sprite/shiny.png");
        assertThat(response.confirmedCount()).isEqualTo(2);
        ArgumentCaptor<RaidEvent> captor = ArgumentCaptor.forClass(RaidEvent.class);
        verify(eventPublisher).publishEvent(captor.capture());
        assertThat(captor.getValue().type()).isEqualTo("raid_created");
        assertThat(captor.getValue().data()).isSameAs(response);
    }

    @Test
    void createWithPastTimeRejectsAndDoesNotPersist() {
        OffsetDateTime past = OffsetDateTime.now().minusMinutes(1);
        assertThatThrownBy(() -> raidService.create(request(past), USER))
                .isInstanceOf(InvalidRaidScheduleException.class)
                .hasMessageContaining("anterior");
        verifyNoInteractions(raidRepository);
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void createWithTimeMoreThanThreeHoursAheadRejects() {
        OffsetDateTime farFuture = OffsetDateTime.now().plusHours(3).plusMinutes(1);
        assertThatThrownBy(() -> raidService.create(request(farFuture), USER))
                .isInstanceOf(InvalidRaidScheduleException.class)
                .hasMessageContaining("3 horas");
        verifyNoInteractions(raidRepository);
    }

    @Test
    void createAtExactlyThreeHoursAheadIsAccepted() {
        OffsetDateTime limit = OffsetDateTime.now().plus(RaidService.MAX_SCHEDULE_AHEAD).minusSeconds(30);
        when(gymRepository.existsById(GYM_ID)).thenReturn(true);
        when(levelRepository.existsById(LEVEL_ID)).thenReturn(true);
        Raid raid = raid(UUID.randomUUID(), limit, USER);
        when(raidRepository.save(any(Raid.class))).thenReturn(raid);
        stubSingleRaidLookups(raid, 0, false);

        assertThat(raidService.create(request(limit), USER).id()).isNotNull();
    }

    @Test
    void createWithUnknownGymOrLevelRejects() {
        OffsetDateTime raidTime = OffsetDateTime.now().plusHours(1);
        when(gymRepository.existsById(GYM_ID)).thenReturn(false);
        assertThatThrownBy(() -> raidService.create(request(raidTime), USER))
                .isInstanceOf(UnknownGymException.class)
                .hasMessageContaining("gimnasio");

        when(gymRepository.existsById(GYM_ID)).thenReturn(true);
        when(levelRepository.existsById(LEVEL_ID)).thenReturn(false);
        assertThatThrownBy(() -> raidService.create(request(raidTime), USER))
                .isInstanceOf(UnknownLevelException.class)
                .hasMessageContaining("nivel");
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void createAcceptsTheTwentiethActiveRaid() {
        OffsetDateTime raidTime = OffsetDateTime.now().plusHours(1);
        when(gymRepository.existsById(GYM_ID)).thenReturn(true);
        when(levelRepository.existsById(LEVEL_ID)).thenReturn(true);
        when(raidRepository.countByCreatedByAndRaidTimeAfter(eq(USER), any(OffsetDateTime.class)))
                .thenReturn(RaidService.MAX_ACTIVE_RAIDS_PER_USER - 1L);
        Raid raid = raid(UUID.randomUUID(), raidTime, USER);
        when(raidRepository.save(any(Raid.class))).thenReturn(raid);
        stubSingleRaidLookups(raid, 0, false);

        assertThat(raidService.create(request(raidTime), USER).id()).isNotNull();
    }

    @Test
    void createRejectsWhenUserAlreadyHasMaxActiveRaids() {
        OffsetDateTime raidTime = OffsetDateTime.now().plusHours(1);
        when(gymRepository.existsById(GYM_ID)).thenReturn(true);
        when(levelRepository.existsById(LEVEL_ID)).thenReturn(true);
        when(raidRepository.countByCreatedByAndRaidTimeAfter(eq(USER), any(OffsetDateTime.class)))
                .thenReturn((long) RaidService.MAX_ACTIVE_RAIDS_PER_USER);

        assertThatThrownBy(() -> raidService.create(request(raidTime), USER))
                .isInstanceOf(RaidLimitExceededException.class)
                .hasMessageContaining(String.valueOf(RaidService.MAX_ACTIVE_RAIDS_PER_USER));
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void listActiveReturnsOnlyRaidsInsideTheWindowWithCountsAndMineFlag() {
        OffsetDateTime now = OffsetDateTime.now();
        Raid first = raid(UUID.randomUUID(), now.plusMinutes(30), "ana");
        Raid second = raid(UUID.randomUUID(), now.minusMinutes(10), "luis");
        when(raidRepository.findByRaidTimeAfter(any(OffsetDateTime.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(first, second)));
        when(confirmationRepository.findByRaidIdIn(anyList())).thenReturn(List.of(
                new RaidConfirmation(first.getId(), "pedro", now),
                new RaidConfirmation(first.getId(), "luis", now),
                new RaidConfirmation(second.getId(), "pedro", now)));
        when(confirmationRepository.findByRaidIdInAndUsername(anyList(), eq(USER)))
                .thenReturn(List.of(new RaidConfirmation(second.getId(), USER, now)));
        when(gymRepository.findAllById(any())).thenReturn(List.of(gym()));
        when(levelRepository.findAllById(any())).thenReturn(List.of(level()));
        when(pokemonRepository.findById(150L)).thenReturn(Optional.of(pokemon()));

        RaidPageResponse result = raidService.listActive(USER, 0, 20);

        assertThat(result.content()).hasSize(2);
        assertThat(result.pageNumber()).isZero();
        assertThat(result.totalElements()).isEqualTo(2);
        RaidResponse firstResponse = result.content().stream().filter(r -> r.id().equals(first.getId())).findFirst().orElseThrow();
        RaidResponse secondResponse = result.content().stream().filter(r -> r.id().equals(second.getId())).findFirst().orElseThrow();
        // initial_confirmed (2) + confirmaciones en la app (2 y 1).
        assertThat(firstResponse.confirmedCount()).isEqualTo(4);
        assertThat(firstResponse.confirmedByMe()).isFalse();
        assertThat(secondResponse.confirmedCount()).isEqualTo(3);
        assertThat(secondResponse.confirmedByMe()).isTrue();
        // El corte enviado al repositorio es now - 20 minutos (excluye inactivas).
        ArgumentCaptor<OffsetDateTime> cutoff = ArgumentCaptor.forClass(OffsetDateTime.class);
        verify(raidRepository).findByRaidTimeAfter(cutoff.capture(), any(Pageable.class));
        assertThat(cutoff.getValue()).isBetween(now.minusMinutes(21), now.minusMinutes(19));
    }

    // --- 2.3 confirmación por usuario ---

    @Test
    void confirmActiveRaidInsertsConfirmationAndBroadcastsAttendance() {
        Raid raid = raid(UUID.randomUUID(), OffsetDateTime.now().plusHours(1), "luis");
        when(raidRepository.findById(raid.getId())).thenReturn(Optional.of(raid));
        // Insert atómico (ON CONFLICT DO NOTHING): 1 fila porque el usuario aún
        // no había confirmado.
        when(confirmationRepository.insertIfAbsent(eq(raid.getId()), eq(USER), any(OffsetDateTime.class)))
                .thenReturn(1);
        // toResponse: ya confirmado tras el insert.
        when(confirmationRepository.existsByRaidIdAndUsername(raid.getId(), USER)).thenReturn(true);
        when(gymRepository.findById(raid.getGymId())).thenReturn(Optional.of(gym()));
        when(levelRepository.findById(raid.getLevelId())).thenReturn(Optional.of(level()));
        when(pokemonRepository.findById((long) raid.getBossId())).thenReturn(Optional.of(pokemon()));
        when(confirmationRepository.countByRaidId(raid.getId())).thenReturn(3L);

        RaidResponse response = raidService.confirm(raid.getId(), USER);

        verify(confirmationRepository).insertIfAbsent(eq(raid.getId()), eq(USER), any(OffsetDateTime.class));
        assertThat(response.confirmedCount()).isEqualTo(5); // initial 2 + 3 confirmaciones
        assertThat(response.confirmedByMe()).isTrue();
        ArgumentCaptor<RaidEvent> captor = ArgumentCaptor.forClass(RaidEvent.class);
        verify(eventPublisher).publishEvent(captor.capture());
        assertThat(captor.getValue().type()).isEqualTo("raid_attendance_changed");
        assertThat(captor.getValue()).isInstanceOfSatisfying(RaidEvent.AttendanceChanged.class,
                event -> {
                    assertThat(event.raidId()).isEqualTo(raid.getId());
                    assertThat(event.confirmedCount()).isEqualTo(5);
                });
    }

    @Test
    void confirmWhenAlreadyConfirmedDoesNotDuplicateNorBroadcast() {
        Raid raid = raid(UUID.randomUUID(), OffsetDateTime.now().plusHours(1), "luis");
        when(raidRepository.findById(raid.getId())).thenReturn(Optional.of(raid));
        // El insert atómico no inserta nada: el conflicto lo absorbe ON CONFLICT
        // porque el usuario ya había confirmado.
        when(confirmationRepository.insertIfAbsent(eq(raid.getId()), eq(USER), any(OffsetDateTime.class)))
                .thenReturn(0);
        stubSingleRaidLookups(raid, 3, true);

        raidService.confirm(raid.getId(), USER);

        verify(confirmationRepository).insertIfAbsent(eq(raid.getId()), eq(USER), any(OffsetDateTime.class));
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void confirmTranslatesForeignKeyViolationToNotFound() {
        Raid raid = raid(UUID.randomUUID(), OffsetDateTime.now().plusHours(1), "luis");
        when(raidRepository.findById(raid.getId())).thenReturn(Optional.of(raid));
        // La raid fue borrada entre requireActiveRaid y el insert: la FK de
        // raid_confirmation.raid_id ya no tiene padre (ON CONFLICT no cubre FK).
        when(confirmationRepository.insertIfAbsent(eq(raid.getId()), eq(USER), any(OffsetDateTime.class)))
                .thenThrow(new DataIntegrityViolationException("violación de la FK de raid_id"));

        assertThatThrownBy(() -> raidService.confirm(raid.getId(), USER))
                .isInstanceOf(RaidNotFoundException.class);
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void confirmInactiveRaidReturnsNotFound() {
        Raid inactive = raid(UUID.randomUUID(), OffsetDateTime.now().minusMinutes(21), "luis");
        when(raidRepository.findById(inactive.getId())).thenReturn(Optional.of(inactive));

        assertThatThrownBy(() -> raidService.confirm(inactive.getId(), USER))
                .isInstanceOf(RaidNotFoundException.class)
                .hasMessageContaining("no está activa");
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void confirmMissingRaidReturnsNotFound() {
        UUID missing = UUID.randomUUID();
        when(raidRepository.findById(missing)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> raidService.confirm(missing, USER))
                .isInstanceOf(RaidNotFoundException.class);
    }

    @Test
    void unconfirmRemovesConfirmationAndBroadcastsAttendance() {
        Raid raid = raid(UUID.randomUUID(), OffsetDateTime.now().plusHours(1), "luis");
        when(raidRepository.findById(raid.getId())).thenReturn(Optional.of(raid));
        when(confirmationRepository.deleteByRaidIdAndUsername(raid.getId(), USER)).thenReturn(1L);
        stubSingleRaidLookups(raid, 2, false);

        RaidResponse response = raidService.unconfirm(raid.getId(), USER);

        assertThat(response.confirmedCount()).isEqualTo(4); // initial 2 + 2
        assertThat(response.confirmedByMe()).isFalse();
        ArgumentCaptor<RaidEvent> captor = ArgumentCaptor.forClass(RaidEvent.class);
        verify(eventPublisher).publishEvent(captor.capture());
        assertThat(captor.getValue().type()).isEqualTo("raid_attendance_changed");
        assertThat(captor.getValue()).isInstanceOfSatisfying(RaidEvent.AttendanceChanged.class,
                event -> {
                    assertThat(event.raidId()).isEqualTo(raid.getId());
                    assertThat(event.confirmedCount()).isEqualTo(4);
                });
    }

    @Test
    void unconfirmWithoutPreviousConfirmationIsIdempotent() {
        Raid raid = raid(UUID.randomUUID(), OffsetDateTime.now().plusHours(1), "luis");
        when(raidRepository.findById(raid.getId())).thenReturn(Optional.of(raid));
        when(confirmationRepository.deleteByRaidIdAndUsername(raid.getId(), USER)).thenReturn(0L);
        stubSingleRaidLookups(raid, 2, false);

        RaidResponse response = raidService.unconfirm(raid.getId(), USER);

        assertThat(response.confirmedCount()).isEqualTo(4);
        verifyNoInteractions(eventPublisher);
    }

    // --- 2.4 borrado por el creador ---

    @Test
    void deleteByOwnerRemovesRaidAndConfirmationsAndBroadcasts() {
        Raid raid = raid(UUID.randomUUID(), OffsetDateTime.now().plusHours(1), USER);
        when(raidRepository.findById(raid.getId())).thenReturn(Optional.of(raid));

        raidService.delete(raid.getId(), USER);

        verify(confirmationRepository).deleteByRaidId(raid.getId());
        verify(raidRepository).delete(raid);
        ArgumentCaptor<RaidEvent> captor = ArgumentCaptor.forClass(RaidEvent.class);
        verify(eventPublisher).publishEvent(captor.capture());
        assertThat(captor.getValue().type()).isEqualTo("raid_deleted");
        assertThat(captor.getValue()).isInstanceOfSatisfying(RaidEvent.Deleted.class,
                event -> assertThat(event.raidId()).isEqualTo(raid.getId()));
    }

    @Test
    void deleteByNonOwnerIsForbidden() {
        Raid raid = raid(UUID.randomUUID(), OffsetDateTime.now().plusHours(1), "luis");
        when(raidRepository.findById(raid.getId())).thenReturn(Optional.of(raid));

        assertThatThrownBy(() -> raidService.delete(raid.getId(), USER))
                .isInstanceOf(AccessDeniedException.class);
        verify(raidRepository, never()).delete(any(Raid.class));
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void deleteMissingRaidReturnsNotFound() {
        UUID missing = UUID.randomUUID();
        when(raidRepository.findById(missing)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> raidService.delete(missing, USER))
                .isInstanceOf(RaidNotFoundException.class);
    }

    // --- 2.5 limpieza programada ---

    @Test
    void cleanupExpiredRemovesOnlyExpiredRaidsAndTheirConfirmations() {
        OffsetDateTime now = OffsetDateTime.now();
        Raid expired1 = raid(UUID.randomUUID(), now.minusHours(25), "ana");
        Raid expired2 = raid(UUID.randomUUID(), now.minusHours(30), "luis");
        when(raidRepository.findByRaidTimeBefore(any(OffsetDateTime.class)))
                .thenReturn(List.of(expired1, expired2));

        int removed = raidService.cleanupExpired();

        assertThat(removed).isEqualTo(2);
        List<UUID> expectedIds = List.of(expired1.getId(), expired2.getId());
        verify(confirmationRepository).deleteByRaidIdIn(expectedIds);
        verify(raidRepository).deleteAllById(expectedIds);
        // El corte es now - 24 horas.
        ArgumentCaptor<OffsetDateTime> cutoff = ArgumentCaptor.forClass(OffsetDateTime.class);
        verify(raidRepository).findByRaidTimeBefore(cutoff.capture());
        assertThat(cutoff.getValue()).isBetween(now.minusHours(24), now.minusHours(24).plus(1, ChronoUnit.MINUTES));
    }

    @Test
    void cleanupExpiredWithNothingToDoChangesNothing() {
        when(raidRepository.findByRaidTimeBefore(any(OffsetDateTime.class))).thenReturn(List.of());

        assertThat(raidService.cleanupExpired()).isZero();
        verify(confirmationRepository, never()).deleteByRaidIdIn(anyList());
        verify(raidRepository, never()).deleteAllById(anyList());
    }
}