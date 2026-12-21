package com.raids.pkmn.level.adapter.out.persistence;

import java.util.List;

import org.springframework.stereotype.Component;

import com.raids.pkmn.level.application.port.out.LevelRepository;
import com.raids.pkmn.level.domain.Level;

/**
 * Adapter de {@link LevelRepository} sobre el repositorio Spring Data
 * {@link LevelJpaRepository}: único lugar del feature que conoce el estado
 * activo del catálogo y el método derivado de Spring Data.
 */
@Component
public class LevelRepositoryAdapter implements LevelRepository {

    /** Estado de un nivel activo en el catálogo. */
    private static final String ACTIVE_STATUS = "A";

    private final LevelJpaRepository levelJpaRepository;

    public LevelRepositoryAdapter(LevelJpaRepository levelJpaRepository) {
        this.levelJpaRepository = levelJpaRepository;
    }

    @Override
    public List<Level> findActiveLevels() {
        return levelJpaRepository.findByStatusOrderByOrderAsc(ACTIVE_STATUS);
    }
}
