package com.raids.pkmn.gym.adapter.out.persistence;

import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.raids.pkmn.gym.domain.Gym;

/**
 * Repositorio Spring Data de gimnasios (change migrate-gyms-to-postgres).
 */
public interface GymJpaRepository extends JpaRepository<Gym, UUID>, JpaSpecificationExecutor<Gym> {

    /**
     * Gimnasios de una ciudad, paginados (coincidencia exacta de ciudad).
     */
    Page<Gym> findByCity(String city, Pageable pageable);

    /**
     * Ciudades distintas presentes en el catálogo, ordenadas alfabéticamente.
     */
    @Query("select distinct g.city from Gym g order by g.city asc")
    List<String> findCities();

    /**
     * Identificadores de los gimnasios de una ciudad (coincidencia exacta).
     */
    @Query("select g.id from Gym g where g.city = :city")
    List<UUID> findIdsByCity(@Param("city") String city);
}