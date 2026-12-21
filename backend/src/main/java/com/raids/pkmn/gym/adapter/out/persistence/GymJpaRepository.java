package com.raids.pkmn.gym.adapter.out.persistence;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.raids.pkmn.gym.domain.Gym;

/**
 * Repositorio Spring Data de gimnasios (change migrate-gyms-to-postgres).
 */
public interface GymJpaRepository extends JpaRepository<Gym, UUID>, JpaSpecificationExecutor<Gym> {

    /**
     * Gimnasios de una ciudad, paginados (coincidencia exacta de ciudad).
     */
    Page<Gym> findByCity(String city, Pageable pageable);
}