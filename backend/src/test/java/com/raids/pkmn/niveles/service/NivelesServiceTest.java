package com.raids.pkmn.niveles.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.raids.pkmn.niveles.data.NivelesDataLoader;
import com.raids.pkmn.niveles.model.NivelInfoRecord;

/**
 * Test unitario de {@link NivelesService}: consulta del catálogo de niveles.
 */
class NivelesServiceTest {

    private static final List<NivelInfoRecord> FIXTURE = List.of(
            new NivelInfoRecord(1L, 1, "Raid común", "🥉"),
            new NivelInfoRecord(2L, 2, "Raid avanzada", "🥈"),
            new NivelInfoRecord(3L, 3, "Raid experta", "🥇"));

    private NivelesDataLoader nivelesDataLoader;
    private NivelesService nivelesService;

    @BeforeEach
    void setUp() {
        nivelesDataLoader = mock(NivelesDataLoader.class);
        when(nivelesDataLoader.getNiveles()).thenReturn(FIXTURE);
        nivelesService = new NivelesService(nivelesDataLoader);
    }

    @Test
    void getNivelesReturnsCatalog() {
        List<NivelInfoRecord> result = nivelesService.getNiveles();

        assertThat(result).hasSize(3);
        assertThat(result.get(0).nivel()).isEqualTo(1);
        assertThat(result.get(1).nivel()).isEqualTo(2);
        assertThat(result.get(2).nivel()).isEqualTo(3);
    }
}
