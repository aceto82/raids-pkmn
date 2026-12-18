package com.raids.pkmn.level.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.raids.pkmn.level.entity.Level;
import com.raids.pkmn.level.repository.LevelJpaRepository;

/**
 * Lógica de uso de niveles de incursión: consulta del catálogo activo
 * sobre la base de datos PostgreSQL (change migrate-gyms-to-postgres).
 */
@Service
public class LevelService {

    /** Estado de un nivel activo en el catálogo. */
    private static final String ACTIVE_STATUS = "A";

    private final LevelJpaRepository levelRepository;

    public LevelService(LevelJpaRepository levelRepository) {
        this.levelRepository = levelRepository;
    }

    /**
     * Devuelve los niveles de incursión con estado activo, en el orden del catálogo.
     */
    public List<Level> getLevels() {
        return levelRepository.findByStatusOrderByOrderAsc(ACTIVE_STATUS);
    }
}