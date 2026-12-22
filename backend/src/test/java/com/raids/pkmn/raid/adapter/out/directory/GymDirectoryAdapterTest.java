package com.raids.pkmn.raid.adapter.out.directory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.raids.pkmn.gym.application.GymReadService;
import com.raids.pkmn.gym.application.GymView;
import com.raids.pkmn.gym.domain.GpsCoordinates;

/**
 * Tests unitarios de {@link GymDirectoryAdapter} (change decouple-raid-service,
 * nivel N2): delegación en {@link GymReadService} y mapeo de la {@code GymView}
 * de {@code gym} a la {@link GymView} de {@code raid} campo a campo.
 */
@ExtendWith(MockitoExtension.class)
class GymDirectoryAdapterTest {

    @Mock
    private GymReadService gymReadService;

    @InjectMocks
    private GymDirectoryAdapter adapter;

    private GymView gym(UUID id, String name) {
        return new GymView(id, name, "Calle 10", "Barrancabermeja",
                new GpsCoordinates(7.06, -73.85), null,
                com.raids.pkmn.gym.domain.GymStatus.ACTIVO, null, null);
    }

    @Test
    void existsDelegatesToReadService() {
        UUID id = UUID.randomUUID();
        when(gymReadService.exists(id)).thenReturn(true);

        assertThat(adapter.exists(id)).isTrue();
    }

    @Test
    void findByIdMapsViewToViewFieldByField() {
        UUID id = UUID.randomUUID();
        when(gymReadService.findById(id)).thenReturn(Optional.of(gym(id, "Gym Centro")));

        Optional<com.raids.pkmn.raid.application.port.out.GymView> result = adapter.findById(id);

        assertThat(result).isPresent();
        com.raids.pkmn.raid.application.port.out.GymView view = result.get();
        assertThat(view.id()).isEqualTo(id);
        assertThat(view.name()).isEqualTo("Gym Centro");
        assertThat(view.address()).isEqualTo("Calle 10");
        assertThat(view.city()).isEqualTo("Barrancabermeja");
        assertThat(view.latitude()).isEqualTo(7.06);
        assertThat(view.longitude()).isEqualTo(-73.85);
    }

    @Test
    void findIdsByCityDelegatesToReadService() {
        UUID id = UUID.randomUUID();
        when(gymReadService.findIdsByCity("Barrancabermeja")).thenReturn(List.of(id));

        assertThat(adapter.findIdsByCity("Barrancabermeja")).containsExactly(id);
    }

    @Test
    void findByIdReturnsEmptyWhenMissing() {
        UUID missing = UUID.randomUUID();
        when(gymReadService.findById(missing)).thenReturn(Optional.empty());

        assertThat(adapter.findById(missing)).isEmpty();
    }

    @Test
    void findAllByIdsIndexesByidAndSkipsMissingIds() {
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        UUID missing = UUID.randomUUID();
        when(gymReadService.findAllByIds(List.of(first, second, missing)))
                .thenReturn(Map.of(first, gym(first, "Gym A"), second, gym(second, "Gym B")));

        Map<UUID, com.raids.pkmn.raid.application.port.out.GymView> result =
                adapter.findAllByIds(List.of(first, second, missing));

        assertThat(result).containsOnlyKeys(first, second);
        assertThat(result.get(first).name()).isEqualTo("Gym A");
        assertThat(result.get(second).name()).isEqualTo("Gym B");
        assertThat(result.get(first).city()).isEqualTo("Barrancabermeja");
    }

    @Test
    void findIdsWithinRadiusDelegatesToReadService() {
        UUID id = UUID.randomUUID();
        when(gymReadService.findIdsWithinRadius(7.06, -73.85, 40)).thenReturn(List.of(id));

        assertThat(adapter.findIdsWithinRadius(7.06, -73.85, 40)).containsExactly(id);
        verify(gymReadService).findIdsWithinRadius(7.06, -73.85, 40);
    }
}
