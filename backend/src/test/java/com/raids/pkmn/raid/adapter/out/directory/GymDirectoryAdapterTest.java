package com.raids.pkmn.raid.adapter.out.directory;

import static org.assertj.core.api.Assertions.assertThat;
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

import com.raids.pkmn.gym.entity.Gym;
import com.raids.pkmn.gym.repository.GymJpaRepository;
import com.raids.pkmn.raid.application.port.out.GymView;

/**
 * Tests unitarios de {@link GymDirectoryAdapter} (change decouple-raid-service,
 * nivel N2): delegación en el repositorio JPA y mapeo entidad {@code Gym} →
 * {@link GymView} campo a campo.
 */
@ExtendWith(MockitoExtension.class)
class GymDirectoryAdapterTest {

    @Mock
    private GymJpaRepository gymRepository;

    @InjectMocks
    private GymDirectoryAdapter adapter;

    private Gym gym(UUID id, String name) {
        return new Gym(id, name, "Calle 10", "Barrancabermeja", 7.06, -73.85);
    }

    @Test
    void existsDelegatesToRepository() {
        UUID id = UUID.randomUUID();
        when(gymRepository.existsById(id)).thenReturn(true);

        assertThat(adapter.exists(id)).isTrue();
    }

    @Test
    void findByIdMapsEntityToViewFieldByField() {
        UUID id = UUID.randomUUID();
        when(gymRepository.findById(id)).thenReturn(Optional.of(gym(id, "Gym Centro")));

        Optional<GymView> result = adapter.findById(id);

        assertThat(result).isPresent();
        GymView view = result.get();
        assertThat(view.id()).isEqualTo(id);
        assertThat(view.name()).isEqualTo("Gym Centro");
        assertThat(view.address()).isEqualTo("Calle 10");
        assertThat(view.city()).isEqualTo("Barrancabermeja");
        assertThat(view.latitude()).isEqualTo(7.06);
        assertThat(view.longitude()).isEqualTo(-73.85);
    }

    @Test
    void findByIdReturnsEmptyWhenMissing() {
        UUID missing = UUID.randomUUID();
        when(gymRepository.findById(missing)).thenReturn(Optional.empty());

        assertThat(adapter.findById(missing)).isEmpty();
    }

    @Test
    void findAllByIdsIndexesByidAndSkipsMissingIds() {
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        UUID missing = UUID.randomUUID();
        when(gymRepository.findAllById(List.of(first, second, missing)))
                .thenReturn(List.of(gym(first, "Gym A"), gym(second, "Gym B")));

        Map<UUID, GymView> result = adapter.findAllByIds(List.of(first, second, missing));

        assertThat(result).containsOnlyKeys(first, second);
        assertThat(result.get(first).name()).isEqualTo("Gym A");
        assertThat(result.get(second).name()).isEqualTo("Gym B");
        assertThat(result.get(first).city()).isEqualTo("Barrancabermeja");
    }
}
