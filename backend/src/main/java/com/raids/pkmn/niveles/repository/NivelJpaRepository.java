package com.raids.pkmn.niveles.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.raids.pkmn.niveles.entity.Nivel;

/**
 * Repositorio Spring Data de niveles de incursión (change migrate-gyms-to-postgres).
 */
public interface NivelJpaRepository extends JpaRepository<Nivel, UUID> {

    /**
     * Niveles con el estado dado, en el orden del catálogo.
     */
    List<Nivel> findByEstadoOrderByOrdenAsc(String estado);
}