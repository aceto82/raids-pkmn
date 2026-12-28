package com.raids.pkmn.gym.adapter.out.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.raids.pkmn.gym.domain.Gym;
import com.raids.pkmn.gym.domain.GymStatus;

/**
 * Repositorio Spring Data de gimnasios (change migrate-gyms-to-postgres).
 */
public interface GymJpaRepository extends JpaRepository<Gym, UUID>, JpaSpecificationExecutor<Gym> {

    /** Gimnasios de una ciudad, paginados, con el estado dado (coincidencia exacta de ciudad). */
    Page<Gym> findByCityAndStatus(String city, GymStatus status, Pageable pageable);

    /** Gimnasios con el estado dado, paginados. */
    Page<Gym> findByStatus(GymStatus status, Pageable pageable);

    /** Gimnasio con el identificador dado y el estado dado, si existe. */
    Optional<Gym> findByIdAndStatus(UUID id, GymStatus status);

    /** Indica si existe un gimnasio con el identificador y el estado dados. */
    boolean existsByIdAndStatus(UUID id, GymStatus status);

    /** Gimnasios creados por el usuario dado, en cualquier estado. */
    List<Gym> findByCreatedBy(String createdBy);

    /**
     * Ciudades distintas de los gimnasios creados por {@code createdBy}, sin
     * importar su estado, ordenadas alfabéticamente.
     */
    @Query("select distinct g.city from Gym g where g.createdBy = :createdBy order by g.city asc")
    List<String> findCitiesByCreatedBy(@Param("createdBy") String createdBy);

    /** Gimnasios con el estado dado. */
    List<Gym> findAllByStatus(GymStatus status);

    /** Número de gimnasios creados por el usuario dado con fecha en {@code [from, to)}. */
    long countByCreatedByAndCreatedAtBetween(String createdBy, java.time.OffsetDateTime from,
                                             java.time.OffsetDateTime to);

    /**
     * Ciudades distintas de gimnasios con el estado dado, ordenadas alfabéticamente.
     */
    @Query("select distinct g.city from Gym g where g.status = :status order by g.city asc")
    List<String> findCities(@Param("status") GymStatus status);

    /**
     * Ciudades distintas de todos los gimnasios, sin importar su estado,
     * ordenadas alfabéticamente (vía de administración).
     */
    @Query("select distinct g.city from Gym g order by g.city asc")
    List<String> findAllCities();

    /**
     * Identificadores de los gimnasios de una ciudad y estado dados (coincidencia exacta).
     */
    @Query("select g.id from Gym g where g.city = :city and g.status = :status")
    List<UUID> findIdsByCity(@Param("city") String city, @Param("status") GymStatus status);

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
    @Query("select g from Gym g where " + HAVERSINE_KM + " <= :radiusKm and g.status = :status"
            + " order by " + HAVERSINE_KM + " asc")
    Page<Gym> searchNearby(@Param("lat") double lat, @Param("lng") double lng,
                           @Param("radiusKm") int radiusKm, @Param("status") GymStatus status,
                           Pageable pageable);

    /**
     * Como {@link #searchNearby}, restringido además a nombre o dirección que
     * coincidan con el patrón {@code searchPattern} (case-insensitive).
     * {@code searchPattern} ya viene escapado por el adapter; el carácter de
     * escape se declara explícitamente con {@code ESCAPE '\'}.
     */
    @Query("select g from Gym g where " + HAVERSINE_KM + " <= :radiusKm and g.status = :status"
            + " and (lower(g.name) like :searchPattern escape '\\' or lower(g.address) like :searchPattern escape '\\')"
            + " order by " + HAVERSINE_KM + " asc")
    Page<Gym> searchNearbyWithSearch(@Param("lat") double lat, @Param("lng") double lng,
                                     @Param("radiusKm") int radiusKm,
                                     @Param("searchPattern") String searchPattern,
                                     @Param("status") GymStatus status, Pageable pageable);

    /**
     * Identificadores de los gimnasios a distancia Haversine menor o igual a
     * {@code radiusKm} km del punto (los consume el filtro de cercanía de
     * raids a través de {@code GymDirectory}).
     */
    @Query("select g.id from Gym g where " + HAVERSINE_KM + " <= :radiusKm and g.status = :status")
    List<UUID> findIdsWithinRadius(@Param("lat") double lat, @Param("lng") double lng,
                                   @Param("radiusKm") int radiusKm, @Param("status") GymStatus status);
}