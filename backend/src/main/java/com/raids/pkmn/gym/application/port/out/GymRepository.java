package com.raids.pkmn.gym.application.port.out;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import com.raids.pkmn.shared.pagination.Page;
import com.raids.pkmn.gym.domain.Gym;
import com.raids.pkmn.gym.domain.GymStatus;

/**
 * Puerto de salida del feature {@code gym} hacia la persistencia: modela la
 * capacidad que los casos de uso necesitan (consultas sobre el catálogo,
 * creación y moderación de gimnasios), sin conocer Spring Data ni JPA.
 * Devuelve el agregado
 * {@link Gym} y {@link Page} propios. Implementado por
 * {@link com.raids.pkmn.gym.adapter.out.persistence.GymRepositoryAdapter}.
 */
public interface GymRepository {

    /**
     * Gimnasios paginados, con filtrado opcional por ciudad (coincidencia exacta)
     * y búsqueda opcional de texto sobre nombre y dirección (case-insensitive).
     * Ambos filtros son combinables. Solo devuelve gimnasios {@code ACTIVO}.
     */
    Page<Gym> search(String city, String search, int page, int size);

    /** Gimnasio con el identificador dado, si existe y es {@code ACTIVO}. */
    Optional<Gym> findById(UUID id);

    /**
     * Gimnasios con los identificadores dados, indexados por su id. Los ids
     * inexistentes simplemente no aparecen en el mapa.
     */
    Map<UUID, Gym> findAllByIds(Collection<UUID> ids);

    /** Indica si existe un gimnasio {@code ACTIVO} con el identificador dado. */
    boolean exists(UUID id);

    /** Ciudades distintas de gimnasios {@code ACTIVO}, ordenadas alfabéticamente. */
    List<String> findCities();

    /** Identificadores de los gimnasios {@code ACTIVO} de la ciudad dada (coincidencia exacta). */
    List<UUID> findIdsByCity(String city);

    /**
     * Gimnasios paginados a distancia Haversine menor o igual a {@code radiusKm}
     * km del punto {@code (lat, lng)}, ordenados por cercanía. La búsqueda de
     * texto opcional restringe además nombre y dirección (case-insensitive).
     */
    Page<Gym> searchNearby(double lat, double lng, int radiusKm, String search, int page, int size);

    /** Identificadores de los gimnasios {@code ACTIVO} a distancia Haversine menor o igual a {@code radiusKm} km del punto. */
    List<UUID> findIdsWithinRadius(double lat, double lng, int radiusKm);

    /**
     * Gimnasios paginados creados por el usuario dado, en cualquier estado,
     * con los filtros opcionales combinables mediante AND: ciudad (coincidencia
     * exacta) y búsqueda de texto sobre nombre y dirección (case-insensitive).
     * Ordenados por {@code createdAt} descendente y desempate por {@code id}
     * para que la paginación sea estable.
     */
    Page<Gym> searchMyGyms(String createdBy, String city, String search, int page, int size);

    /** Gimnasio con el identificador dado, en cualquier estado (vía de administración). */
    Optional<Gym> findByIdForAdmin(UUID id);

    /** Gimnasios con el estado dado (vía de administración). */
    List<Gym> findAllByStatus(GymStatus status);

    /**
     * Gimnasios paginados para la vista de administración (vía de
     * {@code admin}), con los tres filtros opcionales combinables mediante AND:
     * estado, ciudad (coincidencia exacta) y búsqueda de texto sobre nombre y
     * dirección (case-insensitive). Con {@code status} nulo el listado incluye
     * gimnasios de todos los estados, ordenados por {@code createdAt}
     * descendente y desempate por {@code id} para que la paginación sea estable.
     */
    Page<Gym> searchAdmin(GymStatus status, String city, String search, int page, int size);

    /**
     * Ciudades distintas de todos los gimnasios persistidos, sin importar su
     * estado, ordenadas alfabéticamente (vía de administración).
     */
    List<String> findAllCities();

    /**
     * Ciudades distintas de los gimnasios creados por {@code createdBy}, sin
     * importar su estado, ordenadas alfabéticamente.
     */
    List<String> findCitiesByCreatedBy(String createdBy);

    /** Persiste el gimnasio (creación o actualización). */
    Gym save(Gym gym);

    /**
     * Serializa, dentro de la transacción actual, la comprobación del límite
     * diario de creación de {@code createdBy} frente a su inserción:
     * peticiones concurrentes del mismo usuario no pueden superar el máximo
     * (change harden-creation-limits-concurrency).
     */
    void lockCreationLimitForUser(String createdBy);

    /** Número de gimnasios creados por {@code createdBy} con {@code createdAt} en {@code [from, to)}. */
    long countByCreatedByAndCreatedAtBetween(String createdBy, OffsetDateTime from, OffsetDateTime to);
}
