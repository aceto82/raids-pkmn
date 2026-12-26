package com.raids.pkmn.level.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.raids.pkmn.level.domain.Level;

/**
 * Test unitario de {@link LevelRepositoryAdapter}: delegación en el repositorio
 * Spring Data acotando cada consulta al estado activo, de modo que un nivel
 * inactivo es indistinguible de uno inexistente.
 */
class LevelRepositoryAdapterTest {

    private static final Level LEVEL_1 = new Level(UUID.randomUUID(), "Nivel 1", "1️⃣", "A", 1);
    private static final Level MEGA = new Level(UUID.randomUUID(), "MEGA", "Ⓜ️🧬", "A", 6);
    private static final List<Level> FIXTURE = List.of(LEVEL_1, MEGA);

    private static final String ACTIVE_STATUS = "A";

    private LevelJpaRepository levelJpaRepository;
    private LevelRepositoryAdapter levelRepositoryAdapter;

    @BeforeEach
    void setUp() {
        levelJpaRepository = mock(LevelJpaRepository.class);
        levelRepositoryAdapter = new LevelRepositoryAdapter(levelJpaRepository);
    }

    @Test
    void findActiveLevelsReturnsActiveCatalog() {
        when(levelJpaRepository.findByStatusOrderByOrderAsc(ACTIVE_STATUS)).thenReturn(FIXTURE);

        List<Level> result = levelRepositoryAdapter.findActiveLevels();

        assertThat(result).isEqualTo(FIXTURE);
        verify(levelJpaRepository).findByStatusOrderByOrderAsc(ACTIVE_STATUS);
    }

    @Test
    void existsDelegatesWithActiveStatusOnly() {
        UUID id = UUID.randomUUID();
        when(levelJpaRepository.existsByIdAndStatus(id, ACTIVE_STATUS)).thenReturn(true);

        assertThat(levelRepositoryAdapter.exists(id)).isTrue();
        verify(levelJpaRepository).existsByIdAndStatus(id, ACTIVE_STATUS);
    }

    @Test
    void existsIsFalseForInactiveLevel() {
        UUID inactiveId = UUID.randomUUID();
        when(levelJpaRepository.existsByIdAndStatus(inactiveId, ACTIVE_STATUS)).thenReturn(false);

        assertThat(levelRepositoryAdapter.exists(inactiveId)).isFalse();
    }

    @Test
    void findByIdDelegatesWithActiveStatusOnly() {
        UUID id = UUID.randomUUID();
        when(levelJpaRepository.findByIdAndStatus(id, ACTIVE_STATUS)).thenReturn(Optional.of(LEVEL_1));

        Optional<Level> result = levelRepositoryAdapter.findById(id);

        assertThat(result).contains(LEVEL_1);
        verify(levelJpaRepository).findByIdAndStatus(id, ACTIVE_STATUS);
    }

    @Test
    void findByIdIsEmptyWhenLevelDoesNotExistOrIsInactive() {
        UUID missingId = UUID.randomUUID();
        when(levelJpaRepository.findByIdAndStatus(missingId, ACTIVE_STATUS)).thenReturn(Optional.empty());

        assertThat(levelRepositoryAdapter.findById(missingId)).isEmpty();
    }

    @Test
    void findActiveByIdsDelegatesWithActiveStatusOnly() {
        Collection<UUID> ids = List.of(LEVEL_1.getId(), MEGA.getId(), UUID.randomUUID());
        when(levelJpaRepository.findByIdInAndStatus(ids, ACTIVE_STATUS))
                .thenReturn(List.of(LEVEL_1, MEGA));

        List<Level> result = levelRepositoryAdapter.findActiveByIds(ids);

        assertThat(result).containsExactly(LEVEL_1, MEGA);
        verify(levelJpaRepository).findByIdInAndStatus(ids, ACTIVE_STATUS);
    }
}
