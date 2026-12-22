package com.raids.pkmn.level.adapter.out.persistence;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.raids.pkmn.level.domain.Level;

/**
 * Repositorio Spring Data de niveles de incursión (change migrate-gyms-to-postgres).
 */
public interface LevelJpaRepository extends JpaRepository<Level, UUID> {

    /**
     * Niveles con el estado dado, en el orden del catálogo.
     */
    List<Level> findByStatusOrderByOrderAsc(String status);
}