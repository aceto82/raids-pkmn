package com.raids.pkmn.raid.adapter.out.scheduling;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.raids.pkmn.raid.application.RaidWriteService;

/**
 * Test unitario del job de limpieza de retención (change
 * add-backend-coverage-gate, hallazgo #13 del informe de revisión backend de
 * 2026-12-23): el método programado delega en {@link RaidWriteService#cleanupExpired()}
 * tanto cuando hay raids expiradas como cuando no hay ninguna que limpiar. La
 * decisión de qué borrar vive en el servicio; el job solo invoca y registra.
 *
 * Sigue el patrón de {@code PokemonCatalogRefreshJobTest} (job que delega).
 */
@ExtendWith(MockitoExtension.class)
class RaidCleanupJobTest {

    @Mock
    private RaidWriteService writeService;

    @InjectMocks
    private RaidCleanupJob cleanupJob;

    @Test
    void cleanupExpiredRaidsDelegatesToWriteService() {
        when(writeService.cleanupExpired()).thenReturn(3);

        cleanupJob.cleanupExpiredRaids();

        verify(writeService).cleanupExpired();
        verifyNoMoreInteractions(writeService);
    }

    @Test
    void cleanupExpiredRaidsDelegatesEvenWhenThereIsNothingToRemove() {
        when(writeService.cleanupExpired()).thenReturn(0);

        cleanupJob.cleanupExpiredRaids();

        verify(writeService).cleanupExpired();
        verifyNoMoreInteractions(writeService);
    }
}
