package com.raids.pkmn.gym.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.raids.pkmn.gym.application.port.out.GymRepository;
import com.raids.pkmn.gym.domain.GpsCoordinates;
import com.raids.pkmn.gym.domain.Gym;
import com.raids.pkmn.gym.domain.exception.GymNotFoundException;
import com.raids.pkmn.shared.geo.GeoDistance;
import com.raids.pkmn.shared.pagination.Page;

/**
 * Test unitario de {@link GymReadService}: traducción del puerto a views de
 * aplicación y detalle por UUID.
 */
class GymReadServiceTest {

    private static final UUID GYM_ID = UUID.fromString("c6a9f5fa-86cd-56b4-948b-0daa8e106eee");

    private static final Gym GYM = new Gym(GYM_ID, "A M D I S", "Calle 54", "Barrancabermeja", 7.06, -73.83);

    private GymRepository gymRepository;
    private GymReadService gymReadService;

    @BeforeEach
    void setUp() {
        gymRepository = mock(GymRepository.class);
        gymReadService = new GymReadService(gymRepository);
    }

    @Test
    void searchMapsPortPageToViewPageFieldByField() {
        when(gymRepository.search("Barrancabermeja", null, 0, 20))
                .thenReturn(Page.of(List.of(GYM), 0, 20, 1, 1));

        Page<GymView> result = gymReadService.search("Barrancabermeja", null, 0, 20);

        assertThat(result.page()).isEqualTo(0);
        assertThat(result.size()).isEqualTo(20);
        assertThat(result.totalElements()).isEqualTo(1);
        assertThat(result.totalPages()).isEqualTo(1);
        assertThat(result.content()).singleElement().satisfies(view -> {
            assertThat(view.id()).isEqualTo(GYM_ID);
            assertThat(view.name()).isEqualTo("A M D I S");
            assertThat(view.address()).isEqualTo("Calle 54");
            assertThat(view.city()).isEqualTo("Barrancabermeja");
            assertThat(view.coordinates()).isEqualTo(new GpsCoordinates(7.06, -73.83));
        });
        verify(gymRepository).search("Barrancabermeja", null, 0, 20);
    }

    @Test
    void getGymReturnsViewWhenItExists() {
        when(gymRepository.findById(GYM_ID)).thenReturn(Optional.of(GYM));

        GymView result = gymReadService.getGym(GYM_ID);

        assertThat(result.id()).isEqualTo(GYM_ID);
        assertThat(result.name()).isEqualTo("A M D I S");
    }

    @Test
    void getGymThrowsWhenItDoesNotExist() {
        UUID missing = UUID.fromString("00000000-0000-0000-0000-000000000000");
        when(gymRepository.findById(missing)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> gymReadService.getGym(missing))
                .isInstanceOf(GymNotFoundException.class)
                .hasMessageContaining(missing.toString());
    }

    @Test
    void findByIdReturnsEmptyWhenMissing() {
        UUID missing = UUID.randomUUID();
        when(gymRepository.findById(missing)).thenReturn(Optional.empty());

        assertThat(gymReadService.findById(missing)).isEmpty();
    }

    @Test
    void findAllByIdsIndexesViewsByIdAndSkipsMissingIds() {
        UUID second = UUID.randomUUID();
        Gym other = new Gym(second, "Gym B", "Calle 10", "Barrancabermeja", 7.06, -73.85);
        UUID missing = UUID.randomUUID();
        when(gymRepository.findAllByIds(List.of(GYM_ID, second, missing)))
                .thenReturn(Map.of(GYM_ID, GYM, second, other));

        Map<UUID, GymView> result = gymReadService.findAllByIds(List.of(GYM_ID, second, missing));

        assertThat(result).containsOnlyKeys(GYM_ID, second);
        assertThat(result.get(GYM_ID).name()).isEqualTo("A M D I S");
        assertThat(result.get(second).name()).isEqualTo("Gym B");
    }

    @Test
    void existsDelegatesToPort() {
        when(gymRepository.exists(GYM_ID)).thenReturn(true);

        assertThat(gymReadService.exists(GYM_ID)).isTrue();
    }

    @Test
    void listCitiesDelegatesToPort() {
        when(gymRepository.findCities()).thenReturn(List.of("Barrancabermeja", "Bucaramanga"));

        assertThat(gymReadService.listCities()).containsExactly("Barrancabermeja", "Bucaramanga");
        verify(gymRepository).findCities();
    }

    @Test
    void findIdsByCityDelegatesToPort() {
        when(gymRepository.findIdsByCity("Barrancabermeja")).thenReturn(List.of(GYM_ID));

        assertThat(gymReadService.findIdsByCity("Barrancabermeja")).containsExactly(GYM_ID);
        verify(gymRepository).findIdsByCity("Barrancabermeja");
    }

    @Test
    void searchNearbyMapsViewsAndAddsDistanceRoundedToTenths() {
        when(gymRepository.searchNearby(7.0, -73.8, 40, null, 0, 20))
                .thenReturn(Page.of(List.of(GYM), 0, 20, 1, 1));
        double expected = GeoDistance.roundToTenths(
                GeoDistance.kilometersBetween(7.0, -73.8, GYM.getLatitude(), GYM.getLongitude()));

        Page<GymView> result = gymReadService.searchNearby(7.0, -73.8, 40, null, 0, 20);

        assertThat(result.content()).singleElement().satisfies(view -> {
            assertThat(view.id()).isEqualTo(GYM_ID);
            assertThat(view.distanceKm()).isEqualTo(expected);
        });
        verify(gymRepository).searchNearby(7.0, -73.8, 40, null, 0, 20);
    }

    @Test
    void searchNearbyPassesSearchTermThroughToPort() {
        when(gymRepository.searchNearby(7.0, -73.8, 25, "centro", 1, 10))
                .thenReturn(Page.of(List.of(), 1, 10, 0, 0));

        gymReadService.searchNearby(7.0, -73.8, 25, "centro", 1, 10);

        verify(gymRepository).searchNearby(7.0, -73.8, 25, "centro", 1, 10);
    }

    @Test
    void searchMyGymsMapsViewsInAnyStatus() {
        Gym pending = new Gym(java.util.UUID.randomUUID(), "Pendiente", "Calle 9", "Bucaramanga",
                7.1, -73.1, com.raids.pkmn.gym.domain.GymStatus.PENDIENTE, "usuario1",
                java.time.OffsetDateTime.now());
        when(gymRepository.searchMyGyms("usuario1", null, null, 0, 8))
                .thenReturn(Page.of(List.of(pending), 0, 8, 1, 1));

        var result = gymReadService.searchMyGyms("usuario1", null, null, 0, 8);

        assertThat(result.content()).singleElement().satisfies(view -> {
            assertThat(view.status()).isEqualTo(com.raids.pkmn.gym.domain.GymStatus.PENDIENTE);
            assertThat(view.createdBy()).isEqualTo("usuario1");
        });
        assertThat(result.totalElements()).isEqualTo(1);
    }

    @Test
    void listMyCitiesDelegatesToRepository() {
        when(gymRepository.findCitiesByCreatedBy("usuario1"))
                .thenReturn(List.of("Bucaramanga", "Barrancabermeja"));

        assertThat(gymReadService.listMyCities("usuario1"))
                .containsExactly("Bucaramanga", "Barrancabermeja");
    }

    @Test
    void getGymForAdminReturnsNonActiveGym() {
        Gym pending = new Gym(GYM_ID, "Pendiente", "Calle 9", "Bucaramanga", 7.1, -73.1,
                com.raids.pkmn.gym.domain.GymStatus.PENDIENTE, "usuario1",
                java.time.OffsetDateTime.now());
        when(gymRepository.findByIdForAdmin(GYM_ID)).thenReturn(java.util.Optional.of(pending));

        assertThat(gymReadService.getGymForAdmin(GYM_ID).status())
                .isEqualTo(com.raids.pkmn.gym.domain.GymStatus.PENDIENTE);
    }

    @Test
    void findAllByStatusDelegatesToPort() {
        when(gymRepository.findAllByStatus(com.raids.pkmn.gym.domain.GymStatus.PENDIENTE))
                .thenReturn(List.of());

        assertThat(gymReadService.findAllByStatus(com.raids.pkmn.gym.domain.GymStatus.PENDIENTE))
                .isEmpty();
        verify(gymRepository).findAllByStatus(com.raids.pkmn.gym.domain.GymStatus.PENDIENTE);
    }

    @Test
    void searchAdminMapsPortPageToViewPageFieldByField() {
        Gym pending = new Gym(GYM_ID, "Pendiente", "Calle 9", "Bucaramanga", 7.1, -73.1,
                com.raids.pkmn.gym.domain.GymStatus.PENDIENTE, "usuario1",
                java.time.OffsetDateTime.now());
        when(gymRepository.searchAdmin(com.raids.pkmn.gym.domain.GymStatus.PENDIENTE, "Bucaramanga",
                "calle", 1, 8))
                .thenReturn(Page.of(List.of(pending), 1, 8, 9, 2));

        Page<GymView> result = gymReadService.searchAdmin(
                com.raids.pkmn.gym.domain.GymStatus.PENDIENTE, "Bucaramanga", "calle", 1, 8);

        assertThat(result.page()).isEqualTo(1);
        assertThat(result.size()).isEqualTo(8);
        assertThat(result.totalElements()).isEqualTo(9);
        assertThat(result.totalPages()).isEqualTo(2);
        assertThat(result.content()).singleElement().satisfies(view -> {
            assertThat(view.id()).isEqualTo(GYM_ID);
            assertThat(view.status()).isEqualTo(com.raids.pkmn.gym.domain.GymStatus.PENDIENTE);
        });
    }

    @Test
    void searchAdminWithNullStatusIncludesEveryStatus() {
        when(gymRepository.searchAdmin(null, null, null, 0, 8))
                .thenReturn(Page.of(List.of(GYM), 0, 8, 1, 1));

        Page<GymView> result = gymReadService.searchAdmin(null, null, null, 0, 8);

        assertThat(result.content()).hasSize(1);
        verify(gymRepository).searchAdmin(null, null, null, 0, 8);
    }

    @Test
    void listAdminCitiesDelegatesToPort() {
        when(gymRepository.findAllCities()).thenReturn(List.of("Barrancabermeja", "Bucaramanga"));

        assertThat(gymReadService.listAdminCities()).containsExactly("Barrancabermeja", "Bucaramanga");
        verify(gymRepository).findAllCities();
    }

    @Test
    void findIdsWithinRadiusDelegatesToPort() {
        when(gymRepository.findIdsWithinRadius(7.0, -73.8, 40)).thenReturn(List.of(GYM_ID));

        assertThat(gymReadService.findIdsWithinRadius(7.0, -73.8, 40)).containsExactly(GYM_ID);
        verify(gymRepository).findIdsWithinRadius(7.0, -73.8, 40);
    }
}
