package com.raids.pkmn.level.adapter.out.persistence;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.raids.pkmn.level.application.port.out.LevelRepository;
import com.raids.pkmn.level.domain.Level;

/**
 * Adapter de {@link LevelRepository} sobre el repositorio Spring Data
 * {@link LevelJpaRepository}: único lugar del feature que conoce el estado
 * activo del catálogo y el método derivado de Spring Data. Toda consulta se
 * acota al estado activo, de modo que un nivel inactivo es indistinguible de
 * uno inexistente.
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

    @Override
    public boolean exists(UUID id) {
        return levelJpaRepository.existsByIdAndStatus(id, ACTIVE_STATUS);
    }

    @Override
    public Optional<Level> findById(UUID id) {
        return levelJpaRepository.findByIdAndStatus(id, ACTIVE_STATUS);
    }

    @Override
    public List<Level> findActiveByIds(Collection<UUID> ids) {
        return levelJpaRepository.findByIdInAndStatus(ids, ACTIVE_STATUS);
    }
}
