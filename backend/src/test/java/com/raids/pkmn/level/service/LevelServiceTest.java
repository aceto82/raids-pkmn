package com.raids.pkmn.level.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.raids.pkmn.level.entity.Level;
import com.raids.pkmn.level.repository.LevelJpaRepository;

/**
 * Test unitario de {@link LevelService}: consulta del catálogo activo de niveles.
 */
class LevelServiceTest {

    private static final List<Level> FIXTURE = List.of(
            new Level(UUID.randomUUID(), "Nivel 1", "1️⃣", "A", 1),
            new Level(UUID.randomUUID(), "MEGA", "Ⓜ️🧬", "A", 6));

    private LevelJpaRepository levelRepository;
    private LevelService levelService;

    @BeforeEach
    void setUp() {
        levelRepository = mock(LevelJpaRepository.class);
        when(levelRepository.findByStatusOrderByOrderAsc("A")).thenReturn(FIXTURE);
        levelService = new LevelService(levelRepository);
    }

    @Test
    void getLevelsReturnsActiveCatalog() {
        List<Level> result = levelService.getLevels();

        assertThat(result).hasSize(2);
        assertThat(result.get(0).getDescription()).isEqualTo("Nivel 1");
        assertThat(result.get(1).getDescription()).isEqualTo("MEGA");
        verify(levelRepository).findByStatusOrderByOrderAsc("A");
    }
}