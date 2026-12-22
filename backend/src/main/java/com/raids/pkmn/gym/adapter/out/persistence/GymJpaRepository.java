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

    /**
     * Distancia Haversine (km) desde el punto {@code (:lat, :lng)} a cada
     * gimnasio, con la misma fórmula que {@code GeoDistance} en la aplicación.
     * El recorte {@code least(1, ...)} protege {@code asin} de errores de
     * redondeo que lleven el argumento ligeramente por encima de 1.
     */
    String HAVERSINE_KM = "2 * 6371 * asin(least(1, sqrt("
            + "sin(radians((g.latitude - :lat) / 2)) * sin(radians((g.latitude - :lat) / 2))"
            + " + cos(radians(:lat)) * cos(radians(g.latitude))"
            + " * sin(radians((g.longitude - :lng) / 2)) * sin(radians((g.longitude - :lng) / 2))"
            + ")))";

    /**
     * Gimnasios a distancia Haversine menor o igual a {@code radiusKm} km del
     * punto, ordenados por cercanía (la paginación es por cercanía).
     */
    @Query("select g from Gym g where " + HAVERSINE_KM + " <= :radiusKm"
            + " order by " + HAVERSINE_KM + " asc")
    Page<Gym> searchNearby(@Param("lat") double lat, @Param("lng") double lng,
                           @Param("radiusKm") int radiusKm, Pageable pageable);

    /**
     * Como {@link #searchNearby}, restringido además a nombre o dirección que
     * coincidan con el patrón {@code searchPattern} (case-insensitive).
     */
    @Query("select g from Gym g where " + HAVERSINE_KM + " <= :radiusKm"
            + " and (lower(g.name) like :searchPattern or lower(g.address) like :searchPattern)"
            + " order by " + HAVERSINE_KM + " asc")
    Page<Gym> searchNearbyWithSearch(@Param("lat") double lat, @Param("lng") double lng,
                                     @Param("radiusKm") int radiusKm,
                                     @Param("searchPattern") String searchPattern,
                                     Pageable pageable);

    /**
     * Identificadores de los gimnasios a distancia Haversine menor o igual a
     * {@code radiusKm} km del punto (los consume el filtro de cercanía de
     * raids a través de {@code GymDirectory}).
     */
    @Query("select g.id from Gym g where " + HAVERSINE_KM + " <= :radiusKm")
    List<UUID> findIdsWithinRadius(@Param("lat") double lat, @Param("lng") double lng,
                                   @Param("radiusKm") int radiusKm);
}