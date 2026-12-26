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

import com.raids.pkmn.level.application.LevelReadService;
import com.raids.pkmn.raid.application.port.out.LevelView;

/**
 * Tests unitarios de {@link LevelDirectoryAdapter} (change
 * align-level-directory-with-read-service): delegación en el
 * {@code LevelReadService} del feature {@code level} y mapeo de su view a la
 * {@link LevelView} del puerto campo a campo. El filtrado por estado activo se
 * verifica en {@code LevelReadServiceTest} y {@code LevelRepositoryAdapterTest}.
 */
@ExtendWith(MockitoExtension.class)
class LevelDirectoryAdapterTest {

    @Mock
    private LevelReadService levelReadService;

    @InjectMocks
    private LevelDirectoryAdapter adapter;

    private com.raids.pkmn.level.application.LevelView levelView(UUID id, String description) {
        return new com.raids.pkmn.level.application.LevelView(id, description, "icono", "A");
    }

    @Test
    void existsDelegatesToReadService() {
        UUID id = UUID.randomUUID();
        when(levelReadService.exists(id)).thenReturn(true);

        assertThat(adapter.exists(id)).isTrue();
        verify(levelReadService).exists(id);
    }

    @Test
    void existsIsFalseForInactiveLevel() {
        UUID inactiveId = UUID.randomUUID();
        when(levelReadService.exists(inactiveId)).thenReturn(false);

        assertThat(adapter.exists(inactiveId)).isFalse();
    }

    @Test
    void findByIdMapsReadServiceViewFieldByField() {
        UUID id = UUID.randomUUID();
        when(levelReadService.findById(id)).thenReturn(Optional.of(levelView(id, "Nivel 5")));

        Optional<LevelView> result = adapter.findById(id);

        assertThat(result).isPresent();
        LevelView view = result.get();
        assertThat(view.id()).isEqualTo(id);
        assertThat(view.description()).isEqualTo("Nivel 5");
        assertThat(view.icon()).isEqualTo("icono");
        assertThat(view.status()).isEqualTo("A");
    }

    @Test
    void findByIdReturnsEmptyWhenLevelIsMissingOrInactive() {
        UUID missing = UUID.randomUUID();
        when(levelReadService.findById(missing)).thenReturn(Optional.empty());

        assertThat(adapter.findById(missing)).isEmpty();
    }

    @Test
    void findAllByIdsIndexesByIdAndSkipsMissingAndInactiveIds() {
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        UUID missing = UUID.randomUUID();
        List<UUID> ids = List.of(first, second, missing);
        when(levelReadService.findAllByIds(ids))
                .thenReturn(Map.of(
                        first, levelView(first, "Nivel 1"),
                        second, levelView(second, "Nivel 3")));

        Map<UUID, LevelView> result = adapter.findAllByIds(ids);

        assertThat(result).containsOnlyKeys(first, second);
        assertThat(result.get(first).description()).isEqualTo("Nivel 1");
        assertThat(result.get(second).description()).isEqualTo("Nivel 3");
        verify(levelReadService).findAllByIds(ids);
    }

    @Test
    void findAllByIdsReturnsEmptyMapWhenNothingIsResolvable() {
        List<UUID> ids = List.of(UUID.randomUUID());
        when(levelReadService.findAllByIds(ids)).thenReturn(Map.of());

        assertThat(adapter.findAllByIds(ids)).isEmpty();
    }
}
