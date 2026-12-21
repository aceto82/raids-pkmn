package com.raids.pkmn.level.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.raids.pkmn.level.application.port.out.LevelRepository;
import com.raids.pkmn.level.domain.Level;

/**
 * Test unitario de {@link LevelReadService}: consulta del catálogo activo de niveles.
 */
class LevelReadServiceTest {

    private static final List<Level> FIXTURE = List.of(
            new Level(UUID.randomUUID(), "Nivel 1", "1️⃣", "A", 1),
            new Level(UUID.randomUUID(), "MEGA", "Ⓜ️🧬", "A", 6));

    private LevelRepository levelRepository;
    private LevelReadService levelReadService;

    @BeforeEach
    void setUp() {
        levelRepository = mock(LevelRepository.class);
        when(levelRepository.findActiveLevels()).thenReturn(FIXTURE);
        levelReadService = new LevelReadService(levelRepository);
    }

    @Test
    void getLevelsReturnsActiveCatalogAsViews() {
        List<LevelView> result = levelReadService.getLevels();

        assertThat(result).hasSize(2);
        assertThat(result.get(0).id()).isEqualTo(FIXTURE.get(0).getId());
        assertThat(result.get(0).description()).isEqualTo("Nivel 1");
        assertThat(result.get(0).icon()).isEqualTo("1️⃣");
        assertThat(result.get(0).status()).isEqualTo("A");
        assertThat(result.get(1).description()).isEqualTo("MEGA");
        verify(levelRepository).findActiveLevels();
    }
}
