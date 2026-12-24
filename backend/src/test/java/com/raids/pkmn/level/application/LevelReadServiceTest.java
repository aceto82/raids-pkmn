package com.raids.pkmn.level.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.raids.pkmn.level.application.port.out.LevelRepository;
import com.raids.pkmn.level.domain.Level;

/**
 * Test unitario de {@link LevelReadService}: consulta del catálogo activo de
 * niveles y resolución puntual por identificador, siempre acotada a niveles
 * activos (el puerto de persistencia ya filtra por estado, así que un nivel
 * inactivo se representa como inexistente).
 */
class LevelReadServiceTest {

    private static final Level LEVEL_1 = new Level(UUID.randomUUID(), "Nivel 1", "1️⃣", "A", 1);
    private static final Level MEGA = new Level(UUID.randomUUID(), "MEGA", "Ⓜ️🧬", "A", 6);
    private static final List<Level> FIXTURE = List.of(LEVEL_1, MEGA);

    private LevelRepository levelRepository;
    private LevelReadService levelReadService;

    @BeforeEach
    void setUp() {
        levelRepository = mock(LevelRepository.class);
        levelReadService = new LevelReadService(levelRepository);
    }

    @Test
    void getLevelsReturnsActiveCatalogAsViews() {
        when(levelRepository.findActiveLevels()).thenReturn(FIXTURE);

        List<LevelView> result = levelReadService.getLevels();

        assertThat(result).hasSize(2);
        assertThat(result.get(0).id()).isEqualTo(LEVEL_1.getId());
        assertThat(result.get(0).description()).isEqualTo("Nivel 1");
        assertThat(result.get(0).icon()).isEqualTo("1️⃣");
        assertThat(result.get(0).status()).isEqualTo("A");
        assertThat(result.get(1).description()).isEqualTo("MEGA");
        verify(levelRepository).findActiveLevels();
    }

    @Test
    void existsDelegatesToRepository() {
        UUID id = UUID.randomUUID();
        when(levelRepository.exists(id)).thenReturn(true);

        assertThat(levelReadService.exists(id)).isTrue();
        verify(levelRepository).exists(id);
    }

    @Test
    void existsIsFalseForInactiveLevel() {
        UUID inactiveId = UUID.randomUUID();
        when(levelRepository.exists(inactiveId)).thenReturn(false);

        assertThat(levelReadService.exists(inactiveId)).isFalse();
    }

    @Test
    void findByIdMapsEntityToViewFieldByField() {
        UUID id = LEVEL_1.getId();
        when(levelRepository.findById(id)).thenReturn(Optional.of(LEVEL_1));

        Optional<LevelView> result = levelReadService.findById(id);

        assertThat(result).isPresent();
        assertThat(result.get().id()).isEqualTo(id);
        assertThat(result.get().description()).isEqualTo("Nivel 1");
        assertThat(result.get().icon()).isEqualTo("1️⃣");
        assertThat(result.get().status()).isEqualTo("A");
    }

    @Test
    void findByIdIsEmptyWhenLevelDoesNotExistOrIsInactive() {
        UUID missingId = UUID.randomUUID();
        when(levelRepository.findById(missingId)).thenReturn(Optional.empty());

        assertThat(levelReadService.findById(missingId)).isEmpty();
    }

    @Test
    void findAllByIdsIndexesByidAndSkipsMissingAndInactiveIds() {
        UUID missingId = UUID.randomUUID();
        List<UUID> ids = List.of(LEVEL_1.getId(), MEGA.getId(), missingId);
        when(levelRepository.findActiveByIds(ids)).thenReturn(FIXTURE);

        Map<UUID, LevelView> result = levelReadService.findAllByIds(ids);

        assertThat(result).containsOnlyKeys(LEVEL_1.getId(), MEGA.getId());
        assertThat(result.get(LEVEL_1.getId()).description()).isEqualTo("Nivel 1");
        assertThat(result.get(MEGA.getId()).description()).isEqualTo("MEGA");
        verify(levelRepository).findActiveByIds(ids);
    }

    @Test
    void findAllByIdsReturnsEmptyMapWhenNothingIsResolvable() {
        List<UUID> ids = List.of(UUID.randomUUID());
        when(levelRepository.findActiveByIds(ids)).thenReturn(List.of());

        assertThat(levelReadService.findAllByIds(ids)).isEmpty();
        verify(levelRepository, never()).findActiveLevels();
    }
}
