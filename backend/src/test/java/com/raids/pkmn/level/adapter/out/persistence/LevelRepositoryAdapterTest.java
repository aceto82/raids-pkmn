package com.raids.pkmn.level.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.raids.pkmn.level.domain.Level;

/**
 * Test unitario de {@link LevelRepositoryAdapter}: delegación en el repositorio
 * Spring Data filtrando por estado activo.
 */
class LevelRepositoryAdapterTest {

    private static final List<Level> FIXTURE = List.of(
            new Level(UUID.randomUUID(), "Nivel 1", "1️⃣", "A", 1),
            new Level(UUID.randomUUID(), "MEGA", "Ⓜ️🧬", "A", 6));

    private LevelJpaRepository levelJpaRepository;
    private LevelRepositoryAdapter levelRepositoryAdapter;

    @BeforeEach
    void setUp() {
        levelJpaRepository = mock(LevelJpaRepository.class);
        when(levelJpaRepository.findByStatusOrderByOrderAsc("A")).thenReturn(FIXTURE);
        levelRepositoryAdapter = new LevelRepositoryAdapter(levelJpaRepository);
    }

    @Test
    void findActiveLevelsReturnsActiveCatalog() {
        List<Level> result = levelRepositoryAdapter.findActiveLevels();

        assertThat(result).isEqualTo(FIXTURE);
        verify(levelJpaRepository).findByStatusOrderByOrderAsc("A");
    }
}
