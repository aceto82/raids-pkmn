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

import com.raids.pkmn.level.domain.Level;
import com.raids.pkmn.level.adapter.out.persistence.LevelJpaRepository;
import com.raids.pkmn.raid.application.port.out.LevelView;

/**
 * Tests unitarios de {@link LevelDirectoryAdapter} (change decouple-raid-service,
 * nivel N2): delegación en el repositorio JPA y mapeo entidad {@code Level} →
 * {@link LevelView} campo a campo.
 */
@ExtendWith(MockitoExtension.class)
class LevelDirectoryAdapterTest {

    @Mock
    private LevelJpaRepository levelRepository;

    @InjectMocks
    private LevelDirectoryAdapter adapter;

    private Level level(UUID id, String description) {
        return new Level(id, description, "icono", "A", 5);
    }

    @Test
    void existsDelegatesToRepository() {
        UUID id = UUID.randomUUID();
        when(levelRepository.existsById(id)).thenReturn(true);

        assertThat(adapter.exists(id)).isTrue();
    }

    @Test
    void findByIdMapsEntityToViewFieldByField() {
        UUID id = UUID.randomUUID();
        when(levelRepository.findById(id)).thenReturn(Optional.of(level(id, "Nivel 5")));

        Optional<LevelView> result = adapter.findById(id);

        assertThat(result).isPresent();
        LevelView view = result.get();
        assertThat(view.id()).isEqualTo(id);
        assertThat(view.description()).isEqualTo("Nivel 5");
        assertThat(view.icon()).isEqualTo("icono");
        assertThat(view.status()).isEqualTo("A");
    }

    @Test
    void findByIdReturnsEmptyWhenMissing() {
        UUID missing = UUID.randomUUID();
        when(levelRepository.findById(missing)).thenReturn(Optional.empty());

        assertThat(adapter.findById(missing)).isEmpty();
    }

    @Test
    void findAllByIdsIndexesByidAndSkipsMissingIds() {
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        UUID missing = UUID.randomUUID();
        when(levelRepository.findAllById(List.of(first, second, missing)))
                .thenReturn(List.of(level(first, "Nivel 1"), level(second, "Nivel 3")));

        Map<UUID, LevelView> result = adapter.findAllByIds(List.of(first, second, missing));

        assertThat(result).containsOnlyKeys(first, second);
        assertThat(result.get(first).description()).isEqualTo("Nivel 1");
        assertThat(result.get(second).description()).isEqualTo("Nivel 3");
    }
}
