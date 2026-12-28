package com.raids.pkmn.raid.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.lenient;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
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
 * Tests unitarios de {@link RaidReadService} (change add-raid-persistence-and-realtime,
 * tasks 2.1, 2.3, 2.4 y 2.5): validación de horario, listado de activas,
 * confirmaciones idempotentes, borrado por el creador y limpieza de retención.
 *
 * Los eventos se verifican como publicación vía {@link ApplicationEventPublisher}
 * (change fix-sse-events-after-commit): {@code RaidEventListener} los difunde al
 * stream SSE tras el commit de la transacción.
 */
@ExtendWith(MockitoExtension.class)
class RaidReadServiceTest {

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
    private Clock clock;

    @InjectMocks
    private RaidReadService readService;

    /** Instante fijo para pruebas deterministas de ventanas temporales. */
    private static final OffsetDateTime FIXED_NOW =
            OffsetDateTime.parse("2026-12-24T12:00:00Z");

    @BeforeEach
    void setUp() {
        // Lenient: no todos los casos usan el reloj (p. ej. el detalle público de
        // una raid inexistente rechaza antes de consultar la hora).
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

    @Test
    void listActiveReturnsOnlyRaidsInsideTheWindowWithCountsAndMineFlag() {
        OffsetDateTime now = FIXED_NOW;
        Raid first = raid(UUID.randomUUID(), now.plusMinutes(30), "ana");
        Raid second = raid(UUID.randomUUID(), now.minusMinutes(10), "luis");
        when(raidRepository.findByRaidTimeAfter(any(OffsetDateTime.class), eq(0), eq(20)))
                .thenReturn(Page.of(List.of(first, second), 0, 20, 2, 1));
        when(confirmationRepository.findByRaidIdIn(anyList())).thenReturn(List.of(
                new RaidConfirmation(first.getId(), "pedro", now),
                new RaidConfirmation(first.getId(), "luis", now),
                new RaidConfirmation(second.getId(), "pedro", now)));
        when(confirmationRepository.findByRaidIdInAndUsername(anyList(), eq(USER)))
                .thenReturn(List.of(new RaidConfirmation(second.getId(), USER, now)));
        when(gymDirectory.findAllByIds(any())).thenReturn(Map.of(GYM_ID, gym()));
        when(levelDirectory.findAllByIds(any())).thenReturn(Map.of(LEVEL_ID, level()));
        when(pokemonDirectory.findAllByIds(any())).thenReturn(Map.of(150, pokemon()));

        Page<RaidDetailView> result = readService.listActive(USER, 0, 20);

        assertThat(result.content()).hasSize(2);
        assertThat(result.page()).isZero();
        assertThat(result.totalElements()).isEqualTo(2);
        RaidDetailView firstResponse = result.content().stream().filter(r -> r.raid().getId().equals(first.getId())).findFirst().orElseThrow();
        RaidDetailView secondResponse = result.content().stream().filter(r -> r.raid().getId().equals(second.getId())).findFirst().orElseThrow();
        // initial_confirmed (2) + confirmaciones en la app (2 y 1).
        assertThat(firstResponse.confirmedCount()).isEqualTo(4);
        assertThat(firstResponse.confirmedByMe()).isFalse();
        assertThat(secondResponse.confirmedCount()).isEqualTo(3);
        assertThat(secondResponse.confirmedByMe()).isTrue();
        // El corte enviado al repositorio es now - 20 minutos (excluye inactivas).
        ArgumentCaptor<OffsetDateTime> cutoff = ArgumentCaptor.forClass(OffsetDateTime.class);
        verify(raidRepository).findByRaidTimeAfter(cutoff.capture(), eq(0), eq(20));
        assertThat(cutoff.getValue()).isBetween(now.minusMinutes(21), now.minusMinutes(19));
    }

    @Test
    void listActiveWithCityQueriesOnlyGymsOfThatCity() {
        Raid raid = raid(UUID.randomUUID(), FIXED_NOW.plusMinutes(30), "ana");
        when(gymDirectory.findIdsByCity("Barrancabermeja")).thenReturn(List.of(GYM_ID));
        when(raidRepository.findByRaidTimeAfterAndGymIdIn(
                any(OffsetDateTime.class), eq(List.of(GYM_ID)), eq(0), eq(8)))
                .thenReturn(Page.of(List.of(raid), 0, 8, 1, 1));
        when(confirmationRepository.findByRaidIdIn(anyList())).thenReturn(List.of());
        when(confirmationRepository.findByRaidIdInAndUsername(anyList(), eq(USER)))
                .thenReturn(List.of());
        when(gymDirectory.findAllByIds(any())).thenReturn(Map.of(GYM_ID, gym()));
        when(levelDirectory.findAllByIds(any())).thenReturn(Map.of(LEVEL_ID, level()));
        when(pokemonDirectory.findAllByIds(any())).thenReturn(Map.of(150, pokemon()));

        Page<RaidDetailView> result = readService.listActive(USER, "Barrancabermeja", 0, 8);

        assertThat(result.content()).hasSize(1);
        assertThat(result.totalElements()).isEqualTo(1);
        verify(raidRepository, never()).findByRaidTimeAfter(any(OffsetDateTime.class), eq(0), eq(8));
    }

    @Test
    void listActiveWithCityWithoutGymsReturnsEmptyPageWithoutQueryingRaids() {
        when(gymDirectory.findIdsByCity("Ciudad Fantasma")).thenReturn(List.of());

        Page<RaidDetailView> result = readService.listActive(USER, "Ciudad Fantasma", 0, 8);

        assertThat(result.content()).isEmpty();
        assertThat(result.totalElements()).isZero();
        assertThat(result.page()).isZero();
        assertThat(result.size()).isEqualTo(8);
        verifyNoInteractions(raidRepository);
    }

    // --- filtro de cercanía (change add-geolocation-distance-filter) ---

    private static final UUID GYM_ID_FAR = UUID.randomUUID();
    /** Gimnasio cercano al punto del filtro (7.06, -73.85): ~0.5 km. */
    private static final UUID GYM_ID_NEAR = UUID.randomUUID();

    private GymView gymAt(UUID id, double lat, double lng) {
        return new GymView(id, "Gym", "Calle 10", "Barrancabermeja", lat, lng);
    }

    private Raid raidAtGym(UUID id, UUID gymId, OffsetDateTime raidTime) {
        return new Raid(id, gymId, "ana", 150, "Mewtwo", List.of("psychic", "fighting"),
                false, true, LEVEL_ID, "yellow", false, 1, 2, raidTime, FIXED_NOW);
    }

    @Test
    void listActiveNearbyOrdersByDistanceAndAddsDistanceKm() {
        OffsetDateTime now = FIXED_NOW;
        // La raid del gimnasio lejano tiene hora anterior: si el orden fuera por
        // hora, aparecería primero; por cercanía debe quedar segunda.
        Raid far = raidAtGym(UUID.randomUUID(), GYM_ID_FAR, now.plusMinutes(10));
        Raid near = raidAtGym(UUID.randomUUID(), GYM_ID_NEAR, now.plusMinutes(60));
        when(gymDirectory.findIdsWithinRadius(7.06, -73.85, 40))
                .thenReturn(List.of(GYM_ID_NEAR, GYM_ID_FAR));
        when(raidRepository.findAllByRaidTimeAfterAndGymIdIn(any(OffsetDateTime.class), anyList()))
                .thenReturn(List.of(far, near));
        when(confirmationRepository.findByRaidIdIn(anyList())).thenReturn(List.of());
        when(confirmationRepository.findByRaidIdInAndUsername(anyList(), eq(USER)))
                .thenReturn(List.of());
        when(gymDirectory.findAllByIds(any())).thenReturn(Map.of(
                GYM_ID_NEAR, gymAt(GYM_ID_NEAR, 7.065, -73.85),
                GYM_ID_FAR, gymAt(GYM_ID_FAR, 7.2, -74.05)));
        when(levelDirectory.findAllByIds(any())).thenReturn(Map.of(LEVEL_ID, level()));
        when(pokemonDirectory.findAllByIds(any())).thenReturn(Map.of(150, pokemon()));

        Page<RaidDetailView> result = readService.listActiveNearby(USER, 7.06, -73.85, 40, 0, 20);

        assertThat(result.content()).hasSize(2);
        assertThat(result.content().get(0).raid().getId()).isEqualTo(near.getId());
        assertThat(result.content().get(1).raid().getId()).isEqualTo(far.getId());
        assertThat(result.content().get(0).distanceKm())
                .isCloseTo(com.raids.pkmn.shared.geo.GeoDistance.roundToTenths(
                        com.raids.pkmn.shared.geo.GeoDistance.kilometersBetween(
                                7.06, -73.85, 7.065, -73.85)),
                        org.assertj.core.data.Offset.offset(0.05));
        assertThat(result.totalElements()).isEqualTo(2);
    }

    @Test
    void listActiveNearbyPaginatesTheSortedSubset() {
        OffsetDateTime now = FIXED_NOW;
        Raid first = raidAtGym(UUID.randomUUID(), GYM_ID_NEAR, now.plusMinutes(10));
        Raid second = raidAtGym(UUID.randomUUID(), GYM_ID_NEAR, now.plusMinutes(20));
        when(gymDirectory.findIdsWithinRadius(7.06, -73.85, 10))
                .thenReturn(List.of(GYM_ID_NEAR));
        when(raidRepository.findAllByRaidTimeAfterAndGymIdIn(any(OffsetDateTime.class), anyList()))
                .thenReturn(List.of(first, second));
        when(confirmationRepository.findByRaidIdIn(anyList())).thenReturn(List.of());
        when(confirmationRepository.findByRaidIdInAndUsername(anyList(), eq(USER)))
                .thenReturn(List.of());
        when(gymDirectory.findAllByIds(any())).thenReturn(Map.of(GYM_ID_NEAR, gym()));
        when(levelDirectory.findAllByIds(any())).thenReturn(Map.of(LEVEL_ID, level()));
        when(pokemonDirectory.findAllByIds(any())).thenReturn(Map.of(150, pokemon()));

        Page<RaidDetailView> page0 = readService.listActiveNearby(USER, 7.06, -73.85, 10, 0, 1);
        Page<RaidDetailView> page1 = readService.listActiveNearby(USER, 7.06, -73.85, 10, 1, 1);

        assertThat(page0.content()).singleElement().extracting(view -> view.raid().getId())
                .isEqualTo(first.getId());
        assertThat(page1.content()).singleElement().extracting(view -> view.raid().getId())
                .isEqualTo(second.getId());
        assertThat(page0.totalElements()).isEqualTo(2);
        assertThat(page0.totalPages()).isEqualTo(2);
    }

    @Test
    void listActiveNearbyExcludesRaidsOfGymsNoLongerResolvable() {
        // Carrera (change fix-nearby-gym-status-race): el gimnasio lejano dejó de
        // resolverse como activo entre findIdsWithinRadius y findAllByIds; sus
        // raids se descartan en vez de provocar un error (distancia nula).
        OffsetDateTime now = FIXED_NOW;
        Raid kept = raidAtGym(UUID.randomUUID(), GYM_ID_NEAR, now.plusMinutes(10));
        Raid dropped = raidAtGym(UUID.randomUUID(), GYM_ID_FAR, now.plusMinutes(30));
        when(gymDirectory.findIdsWithinRadius(7.06, -73.85, 40))
                .thenReturn(List.of(GYM_ID_NEAR, GYM_ID_FAR));
        when(raidRepository.findAllByRaidTimeAfterAndGymIdIn(any(OffsetDateTime.class), anyList()))
                .thenReturn(List.of(dropped, kept));
        when(confirmationRepository.findByRaidIdIn(anyList())).thenReturn(List.of());
        when(confirmationRepository.findByRaidIdInAndUsername(anyList(), eq(USER)))
                .thenReturn(List.of());
        when(gymDirectory.findAllByIds(any())).thenReturn(Map.of(GYM_ID_NEAR, gym()));
        when(levelDirectory.findAllByIds(any())).thenReturn(Map.of(LEVEL_ID, level()));
        when(pokemonDirectory.findAllByIds(any())).thenReturn(Map.of(150, pokemon()));

        Page<RaidDetailView> result = readService.listActiveNearby(USER, 7.06, -73.85, 40, 0, 20);

        assertThat(result.content()).singleElement()
                .extracting(view -> view.raid().getId()).isEqualTo(kept.getId());
        assertThat(result.content().getFirst().distanceKm()).isNotNull();
        assertThat(result.totalElements()).isEqualTo(1);
        assertThat(result.totalPages()).isEqualTo(1);
    }

    @Test
    void listActiveNearbyWithoutGymsInRadiusReturnsEmptyPageWithoutQueryingRaids() {
        when(gymDirectory.findIdsWithinRadius(7.06, -73.85, 10)).thenReturn(List.of());

        Page<RaidDetailView> result = readService.listActiveNearby(USER, 7.06, -73.85, 10, 0, 8);

        assertThat(result.content()).isEmpty();
        assertThat(result.totalElements()).isZero();
        assertThat(result.page()).isZero();
        assertThat(result.size()).isEqualTo(8);
        verifyNoInteractions(raidRepository);
    }

    // --- Detalle público por id (change add-public-raid-share-view, task 1.1) ---

    @Test
    void getPublicByIdReturnsActiveRaidWithUserFlagsFalse() {
        Raid raid = raid(UUID.randomUUID(), FIXED_NOW.plusMinutes(30), "ana");
        when(raidRepository.findById(raid.getId())).thenReturn(Optional.of(raid));
        when(confirmationRepository.findByRaidIdIn(anyList()))
                .thenReturn(List.of(new RaidConfirmation(raid.getId(), "pedro", FIXED_NOW)));
        when(gymDirectory.findAllByIds(any())).thenReturn(Map.of(GYM_ID, gym()));
        when(levelDirectory.findAllByIds(any())).thenReturn(Map.of(LEVEL_ID, level()));
        when(pokemonDirectory.findAllByIds(any())).thenReturn(Map.of(150, pokemon()));

        RaidDetailView view = readService.getPublicById(raid.getId());

        assertThat(view.raid()).isSameAs(raid);
        // initial_confirmed (2) + 1 confirmación en la app.
        assertThat(view.confirmedCount()).isEqualTo(3);
        // Sin usuario actual: los indicadores de sesión van en falso.
        assertThat(view.confirmedByMe()).isFalse();
        assertThat(view.canDelete()).isFalse();
        assertThat(view.distanceKm()).isNull();
        assertThat(view.gym().id()).isEqualTo(GYM_ID);
        assertThat(view.level().id()).isEqualTo(LEVEL_ID);
        // La lectura pública no consulta quién confirmó.
        verify(confirmationRepository, never()).findByRaidIdInAndUsername(anyList(), any());
    }

    @Test
    void getPublicByIdOfMissingRaidThrowsNotFound() {
        UUID id = UUID.randomUUID();
        when(raidRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> readService.getPublicById(id))
                .isInstanceOf(RaidNotFoundException.class);
    }

    @Test
    void getPublicByIdOfInactiveRaidThrowsNotFound() {
        // Raid cuya ventana activa (20 minutos) ya terminó.
        Raid raid = raid(UUID.randomUUID(), FIXED_NOW.minusMinutes(30), "ana");
        when(raidRepository.findById(raid.getId())).thenReturn(Optional.of(raid));

        assertThatThrownBy(() -> readService.getPublicById(raid.getId()))
                .isInstanceOf(RaidNotFoundException.class);
        verifyNoInteractions(confirmationRepository, gymDirectory, levelDirectory, pokemonDirectory);
    }

}
