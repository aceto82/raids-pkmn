package com.raids.pkmn.raid.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;

import com.raids.pkmn.raid.domain.Raid;
import com.raids.pkmn.raid.domain.RaidSchedule;
import com.raids.pkmn.raid.domain.RaidConfirmation;
import com.raids.pkmn.raid.domain.exception.InvalidRaidScheduleException;
import com.raids.pkmn.raid.domain.exception.RaidLimitExceededException;
import com.raids.pkmn.raid.domain.exception.RaidNotFoundException;
import com.raids.pkmn.raid.domain.exception.UnknownGymException;
import com.raids.pkmn.raid.domain.exception.UnknownLevelException;
import com.raids.pkmn.raid.application.port.out.RaidConfirmationRepository;
import com.raids.pkmn.raid.application.port.out.RaidRepository;
import com.raids.pkmn.raid.application.port.out.GymDirectory;
import com.raids.pkmn.raid.application.port.out.GymView;
import com.raids.pkmn.raid.application.port.out.LevelDirectory;
import com.raids.pkmn.raid.application.port.out.LevelView;
import com.raids.pkmn.raid.application.port.out.PokemonDirectory;
import com.raids.pkmn.raid.application.port.out.PokemonView;
import com.raids.pkmn.raid.application.port.out.RaidEventPublisher;
import com.raids.pkmn.shared.pagination.Page;
import com.raids.pkmn.raid.adapter.in.web.RaidPageResponse;
import com.raids.pkmn.raid.adapter.in.web.RaidResponse;

/**
 * Tests unitarios de {@link RaidWriteService} (change add-raid-persistence-and-realtime,
 * tasks 2.1, 2.3, 2.4 y 2.5): validación de horario, listado de activas,
 * confirmaciones idempotentes, borrado por el creador y limpieza de retención.
 *
 * Los eventos se verifican como publicación vía {@link ApplicationEventPublisher}
 * (change fix-sse-events-after-commit): {@code RaidEventListener} los difunde al
 * stream SSE tras el commit de la transacción.
 */
@ExtendWith(MockitoExtension.class)
class RaidWriteServiceTest {

    private static final UUID GYM_ID = UUID.randomUUID();
    private static final UUID LEVEL_ID = UUID.randomUUID();
    private static final String USER = "ana";

    @Mock
    private RaidRepository raidRepository;

    @Mock
    private RaidConfirmationRepository confirmationRepository;

    @Mock
    private GymDirectory gymDirectory;

    @Mock
    private LevelDirectory levelDirectory;

    @Mock
    private PokemonDirectory pokemonDirectory;

    @Mock
    private RaidEventPublisher eventPublisher;

    @Mock
    private Clock clock;

    @InjectMocks
    private RaidWriteService writeService;

    /** Instante fijo para pruebas deterministas de ventanas temporales. */
    private static final OffsetDateTime FIXED_NOW =
            OffsetDateTime.parse("2026-12-24T12:00:00Z");

    @BeforeEach
    void setUp() {
        lenient().when(clock.instant()).thenReturn(FIXED_NOW.toInstant());
        lenient().when(clock.getZone()).thenReturn(ZoneId.of("UTC"));
    }

    private GymView gym() {
        return new GymView(GYM_ID, "Gym Centro", "Calle 10", "Barrancabermeja", 7.06, -73.85);
    }

    private LevelView level() {
        return new LevelView(LEVEL_ID, "Nivel 5", "icono", "A");
    }

    private PokemonView pokemon() {
        return new PokemonView("https://sprite/front.png", "https://sprite/shiny.png");
    }

    private Raid raid(UUID id, OffsetDateTime raidTime, String createdBy) {
        return new Raid(id, GYM_ID, createdBy, 150, "Mewtwo", List.of("psychic", "fighting"),
                false, true, LEVEL_ID, "yellow", false, 1, 2, raidTime, FIXED_NOW);
    }

    private RaidCreateCommand command(OffsetDateTime raidTime) {
        return new RaidCreateCommand(GYM_ID, 150, "Mewtwo", List.of("psychic", "fighting"),
                false, true, LEVEL_ID, "yellow", false, 1, 2, raidTime);
    }

    private void stubSingleRaidLookups(Raid raid, long confirmationCount, boolean confirmedByMe) {
        when(gymDirectory.findById(raid.getGymId())).thenReturn(Optional.of(gym()));
        when(levelDirectory.findById(raid.getLevelId())).thenReturn(Optional.of(level()));
        when(pokemonDirectory.findById(raid.getBossId())).thenReturn(Optional.of(pokemon()));
        when(confirmationRepository.countByRaidId(raid.getId())).thenReturn(confirmationCount);
        when(confirmationRepository.existsByRaidIdAndUsername(raid.getId(), USER)).thenReturn(confirmedByMe);
    }

    @Test
    void createWithValidSchedulePersistsAndBroadcastsRaidCreated() {
        OffsetDateTime raidTime = FIXED_NOW.plusHours(1);
        Raid raid = raid(UUID.randomUUID(), raidTime, USER);
        when(gymDirectory.exists(GYM_ID)).thenReturn(true);
        when(levelDirectory.exists(LEVEL_ID)).thenReturn(true);
        when(raidRepository.save(any(Raid.class))).thenReturn(raid);
        stubSingleRaidLookups(raid, 0, false);

        RaidDetailView response = writeService.create(command(raidTime), USER);

        assertThat(response.raid().getId()).isEqualTo(raid.getId());
        assertThat(response.gym().name()).isEqualTo("Gym Centro");
        assertThat(response.level().description()).isEqualTo("Nivel 5");
        assertThat(response.bossTypes()).containsExactly("psychic", "fighting");
        assertThat(response.pokemon().frontDefault()).isEqualTo("https://sprite/front.png");
        assertThat(response.pokemon().frontShiny()).isEqualTo("https://sprite/shiny.png");
        assertThat(response.confirmedCount()).isEqualTo(2);
        verify(eventPublisher).publishCreated(response);
    }


    @Test
    void createWithPastTimeRejectsAndDoesNotPersist() {
        OffsetDateTime past = FIXED_NOW.minusMinutes(1);
        assertThatThrownBy(() -> writeService.create(command(past), USER))
                .isInstanceOf(InvalidRaidScheduleException.class)
                .hasMessageContaining("anterior");
        verifyNoInteractions(raidRepository);
        verifyNoInteractions(eventPublisher);
    }


    @Test
    void createWithTimeMoreThanThreeHoursAheadRejects() {
        OffsetDateTime farFuture = FIXED_NOW.plusHours(3).plusMinutes(1);
        assertThatThrownBy(() -> writeService.create(command(farFuture), USER))
                .isInstanceOf(InvalidRaidScheduleException.class)
                .hasMessageContaining("3 horas");
        verifyNoInteractions(raidRepository);
    }


    @Test
    void createAtExactlyThreeHoursAheadIsAccepted() {
        OffsetDateTime limit = FIXED_NOW.plus(RaidSchedule.MAX_SCHEDULE_AHEAD).minusSeconds(30);
        when(gymDirectory.exists(GYM_ID)).thenReturn(true);
        when(levelDirectory.exists(LEVEL_ID)).thenReturn(true);
        Raid raid = raid(UUID.randomUUID(), limit, USER);
        when(raidRepository.save(any(Raid.class))).thenReturn(raid);
        stubSingleRaidLookups(raid, 0, false);

        assertThat(writeService.create(command(limit), USER).raid().getId()).isNotNull();
    }


    @Test
    void createWithUnknownGymOrLevelRejects() {
        OffsetDateTime raidTime = FIXED_NOW.plusHours(1);
        when(gymDirectory.exists(GYM_ID)).thenReturn(false);
        assertThatThrownBy(() -> writeService.create(command(raidTime), USER))
                .isInstanceOf(UnknownGymException.class)
                .hasMessageContaining("gimnasio");

        when(gymDirectory.exists(GYM_ID)).thenReturn(true);
        when(levelDirectory.exists(LEVEL_ID)).thenReturn(false);
        assertThatThrownBy(() -> writeService.create(command(raidTime), USER))
                .isInstanceOf(UnknownLevelException.class)
                .hasMessageContaining("nivel");
        verifyNoInteractions(eventPublisher);
    }


    @Test
    void createAcceptsTheTwentiethActiveRaid() {
        OffsetDateTime raidTime = FIXED_NOW.plusHours(1);
        when(gymDirectory.exists(GYM_ID)).thenReturn(true);
        when(levelDirectory.exists(LEVEL_ID)).thenReturn(true);
        when(raidRepository.countByCreatedByAndRaidTimeAfter(eq(USER), any(OffsetDateTime.class)))
                .thenReturn(RaidWriteService.MAX_ACTIVE_RAIDS_PER_USER - 1L);
        Raid raid = raid(UUID.randomUUID(), raidTime, USER);
        when(raidRepository.save(any(Raid.class))).thenReturn(raid);
        stubSingleRaidLookups(raid, 0, false);

        assertThat(writeService.create(command(raidTime), USER).raid().getId()).isNotNull();
    }


    @Test
    void createRejectsWhenUserAlreadyHasMaxActiveRaids() {
        OffsetDateTime raidTime = FIXED_NOW.plusHours(1);
        when(gymDirectory.exists(GYM_ID)).thenReturn(true);
        when(levelDirectory.exists(LEVEL_ID)).thenReturn(true);
        when(raidRepository.countByCreatedByAndRaidTimeAfter(eq(USER), any(OffsetDateTime.class)))
                .thenReturn((long) RaidWriteService.MAX_ACTIVE_RAIDS_PER_USER);

        assertThatThrownBy(() -> writeService.create(command(raidTime), USER))
                .isInstanceOf(RaidLimitExceededException.class)
                .hasMessageContaining(String.valueOf(RaidWriteService.MAX_ACTIVE_RAIDS_PER_USER));
        verifyNoInteractions(eventPublisher);
    }


    @Test
    void confirmActiveRaidInsertsConfirmationAndBroadcastsAttendance() {
        Raid raid = raid(UUID.randomUUID(), FIXED_NOW.plusHours(1), "luis");
        when(raidRepository.findById(raid.getId())).thenReturn(Optional.of(raid));
        // Insert atómico (ON CONFLICT DO NOTHING): 1 fila porque el usuario aún
        // no había confirmado.
        when(confirmationRepository.insertIfAbsent(eq(raid.getId()), eq(USER), any(OffsetDateTime.class)))
                .thenReturn(1);
        // toResponse: ya confirmado tras el insert.
        when(confirmationRepository.existsByRaidIdAndUsername(raid.getId(), USER)).thenReturn(true);
        when(gymDirectory.findById(raid.getGymId())).thenReturn(Optional.of(gym()));
        when(levelDirectory.findById(raid.getLevelId())).thenReturn(Optional.of(level()));
        when(pokemonDirectory.findById(raid.getBossId())).thenReturn(Optional.of(pokemon()));
        when(confirmationRepository.countByRaidId(raid.getId())).thenReturn(3L);

        RaidDetailView response = writeService.confirm(raid.getId(), USER);

        verify(confirmationRepository).insertIfAbsent(eq(raid.getId()), eq(USER), any(OffsetDateTime.class));
        assertThat(response.confirmedCount()).isEqualTo(5); // initial 2 + 3 confirmaciones
        assertThat(response.confirmedByMe()).isTrue();
        verify(eventPublisher).publishAttendanceChanged(raid.getId(), 5);
    }


    @Test
    void confirmWhenAlreadyConfirmedDoesNotDuplicateNorBroadcast() {
        Raid raid = raid(UUID.randomUUID(), FIXED_NOW.plusHours(1), "luis");
        when(raidRepository.findById(raid.getId())).thenReturn(Optional.of(raid));
        // El insert atómico no inserta nada: el conflicto lo absorbe ON CONFLICT
        // porque el usuario ya había confirmado.
        when(confirmationRepository.insertIfAbsent(eq(raid.getId()), eq(USER), any(OffsetDateTime.class)))
                .thenReturn(0);
        stubSingleRaidLookups(raid, 3, true);

        writeService.confirm(raid.getId(), USER);

        verify(confirmationRepository).insertIfAbsent(eq(raid.getId()), eq(USER), any(OffsetDateTime.class));
        verifyNoInteractions(eventPublisher);
    }


    @Test
    void confirmTranslatesForeignKeyViolationToNotFound() {
        Raid raid = raid(UUID.randomUUID(), FIXED_NOW.plusHours(1), "luis");
        when(raidRepository.findById(raid.getId())).thenReturn(Optional.of(raid));
        // La raid fue borrada entre requireActiveRaid y el insert: la FK de
        // raid_confirmation.raid_id ya no tiene padre (ON CONFLICT no cubre FK).
        when(confirmationRepository.insertIfAbsent(eq(raid.getId()), eq(USER), any(OffsetDateTime.class)))
                .thenThrow(new DataIntegrityViolationException("violación de la FK de raid_id"));

        assertThatThrownBy(() -> writeService.confirm(raid.getId(), USER))
                .isInstanceOf(RaidNotFoundException.class);
        verifyNoInteractions(eventPublisher);
    }


    @Test
    void confirmInactiveRaidReturnsNotFound() {
        Raid inactive = raid(UUID.randomUUID(), FIXED_NOW.minusMinutes(21), "luis");
        when(raidRepository.findById(inactive.getId())).thenReturn(Optional.of(inactive));

        assertThatThrownBy(() -> writeService.confirm(inactive.getId(), USER))
                .isInstanceOf(RaidNotFoundException.class)
                .hasMessageContaining("no está activa");
        verifyNoInteractions(eventPublisher);
    }


    @Test
    void confirmMissingRaidReturnsNotFound() {
        UUID missing = UUID.randomUUID();
        when(raidRepository.findById(missing)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> writeService.confirm(missing, USER))
                .isInstanceOf(RaidNotFoundException.class);
    }


    @Test
    void unconfirmRemovesConfirmationAndBroadcastsAttendance() {
        Raid raid = raid(UUID.randomUUID(), FIXED_NOW.plusHours(1), "luis");
        when(raidRepository.findById(raid.getId())).thenReturn(Optional.of(raid));
        when(confirmationRepository.deleteByRaidIdAndUsername(raid.getId(), USER)).thenReturn(1L);
        stubSingleRaidLookups(raid, 2, false);

        RaidDetailView response = writeService.unconfirm(raid.getId(), USER);

        assertThat(response.confirmedCount()).isEqualTo(4); // initial 2 + 2
        assertThat(response.confirmedByMe()).isFalse();
        verify(eventPublisher).publishAttendanceChanged(raid.getId(), 4);
    }


    @Test
    void unconfirmWithoutPreviousConfirmationIsIdempotent() {
        Raid raid = raid(UUID.randomUUID(), FIXED_NOW.plusHours(1), "luis");
        when(raidRepository.findById(raid.getId())).thenReturn(Optional.of(raid));
        when(confirmationRepository.deleteByRaidIdAndUsername(raid.getId(), USER)).thenReturn(0L);
        stubSingleRaidLookups(raid, 2, false);

        RaidDetailView response = writeService.unconfirm(raid.getId(), USER);

        assertThat(response.confirmedCount()).isEqualTo(4);
        verifyNoInteractions(eventPublisher);
    }

    // --- 2.4 borrado por el creador ---


    @Test
    void deleteByOwnerRemovesRaidAndConfirmationsAndBroadcasts() {
        Raid raid = raid(UUID.randomUUID(), FIXED_NOW.plusHours(1), USER);
        when(raidRepository.findById(raid.getId())).thenReturn(Optional.of(raid));

        writeService.delete(raid.getId(), USER);

        verify(confirmationRepository).deleteByRaidId(raid.getId());
        verify(raidRepository).delete(raid);
        verify(eventPublisher).publishDeleted(raid.getId());
    }


    @Test
    void deleteByNonOwnerIsForbidden() {
        Raid raid = raid(UUID.randomUUID(), FIXED_NOW.plusHours(1), "luis");
        when(raidRepository.findById(raid.getId())).thenReturn(Optional.of(raid));

        assertThatThrownBy(() -> writeService.delete(raid.getId(), USER))
                .isInstanceOf(AccessDeniedException.class);
        verify(raidRepository, never()).delete(any(Raid.class));
        verifyNoInteractions(eventPublisher);
    }


    @Test
    void deleteMissingRaidReturnsNotFound() {
        UUID missing = UUID.randomUUID();
        when(raidRepository.findById(missing)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> writeService.delete(missing, USER))
                .isInstanceOf(RaidNotFoundException.class);
    }

    // --- 2.5 limpieza programada ---


    @Test
    void cleanupExpiredDeletesOnlyRaidsExpiredAtTheRetentionCutoff() {
        // La decisión de qué borrar se toma en la base de datos: el servicio solo
        // fija el corte (now - 24 h) y delega los dos borrados (confirmaciones
        // primero, raids después).
        when(confirmationRepository.deleteByRaidTimeBefore(any(OffsetDateTime.class))).thenReturn(2L);
        when(raidRepository.deleteByRaidTimeBefore(any(OffsetDateTime.class))).thenReturn(1L);

        int removed = writeService.cleanupExpired();

        assertThat(removed).isEqualTo(1);
        ArgumentCaptor<OffsetDateTime> cutoff = ArgumentCaptor.forClass(OffsetDateTime.class);
        verify(confirmationRepository).deleteByRaidTimeBefore(cutoff.capture());
        verify(raidRepository).deleteByRaidTimeBefore(cutoff.capture());
        // El corte es now - 24 horas.
        assertThat(cutoff.getValue()).isBetween(FIXED_NOW.minusHours(24), FIXED_NOW.minusHours(24).plus(1, ChronoUnit.MINUTES));
        verifyNoMoreInteractions(confirmationRepository, raidRepository);
    }


    @Test
    void cleanupExpiredWithNothingToDoChangesNothing() {
        when(confirmationRepository.deleteByRaidTimeBefore(any(OffsetDateTime.class))).thenReturn(0L);
        when(raidRepository.deleteByRaidTimeBefore(any(OffsetDateTime.class))).thenReturn(0L);

        assertThat(writeService.cleanupExpired()).isZero();
        verify(confirmationRepository).deleteByRaidTimeBefore(any(OffsetDateTime.class));
        verify(raidRepository).deleteByRaidTimeBefore(any(OffsetDateTime.class));
        verifyNoMoreInteractions(confirmationRepository, raidRepository);
    }
}
