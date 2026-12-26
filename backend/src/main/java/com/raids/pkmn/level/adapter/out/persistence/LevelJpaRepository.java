package com.raids.pkmn.level.adapter.out.persistence;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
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

    /**
     * Indica si existe un nivel con el identificador dado y el estado dado.
     */
    boolean existsByIdAndStatus(UUID id, String status);

    /**
     * Nivel con el identificador dado y el estado dado, si existe.
     */
    Optional<Level> findByIdAndStatus(UUID id, String status);

    /**
     * Niveles con los identificadores dados y el estado dado. Los ids que no
     * existen o no tienen el estado dado no aparecen en el resultado.
     */
    List<Level> findByIdInAndStatus(Collection<UUID> ids, String status);
}