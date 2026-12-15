package com.raids.pkmn.niveles.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.raids.pkmn.niveles.entity.Nivel;
import com.raids.pkmn.niveles.repository.NivelJpaRepository;

/**
 * Test unitario de {@link NivelesService}: consulta del catálogo activo de niveles.
 */
class NivelesServiceTest {

    private static final List<Nivel> FIXTURE = List.of(
            new Nivel(UUID.randomUUID(), "Nivel 1", "1️⃣", "A", 1),
            new Nivel(UUID.randomUUID(), "MEGA", "Ⓜ️🧬", "A", 6));

    private NivelJpaRepository nivelRepository;
    private NivelesService nivelesService;

    @BeforeEach
    void setUp() {
        nivelRepository = mock(NivelJpaRepository.class);
        when(nivelRepository.findByEstadoOrderByOrdenAsc("A")).thenReturn(FIXTURE);
        nivelesService = new NivelesService(nivelRepository);
    }

    @Test
    void getNivelesReturnsActiveCatalog() {
        List<Nivel> result = nivelesService.getNiveles();

        assertThat(result).hasSize(2);
        assertThat(result.get(0).getDescripcion()).isEqualTo("Nivel 1");
        assertThat(result.get(1).getDescripcion()).isEqualTo("MEGA");
        verify(nivelRepository).findByEstadoOrderByOrdenAsc("A");
    }
}