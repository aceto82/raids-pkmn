package com.raids.pkmn.gym.application.port.out;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import com.raids.pkmn.gym.application.GymPage;
import com.raids.pkmn.gym.domain.Gym;

/**
 * Puerto de salida del feature {@code gym} hacia la persistencia: modela la
 * capacidad que el caso de uso necesita (consultas de solo lectura sobre el
 * catálogo precargado), sin conocer Spring Data ni JPA. Devuelve el agregado
 * {@link Gym} y {@link GymPage} propios. Implementado por
 * {@link com.raids.pkmn.gym.adapter.out.persistence.GymRepositoryAdapter}.
 */
public interface GymRepository {

    /**
     * Gimnasios paginados, con filtrado opcional por ciudad (coincidencia exacta)
     * y búsqueda opcional de texto sobre nombre y dirección (case-insensitive).
     * Ambos filtros son combinables.
     */
    GymPage<Gym> search(String city, String search, int page, int size);

    /** Gimnasio con el identificador dado, si existe. */
    Optional<Gym> findById(UUID id);

    /**
     * Gimnasios con los identificadores dados, indexados por su id. Los ids
     * inexistentes simplemente no aparecen en el mapa.
     */
    Map<UUID, Gym> findAllByIds(Collection<UUID> ids);

    /** Indica si existe un gimnasio con el identificador dado. */
    boolean exists(UUID id);

    /** Ciudades distintas presentes en el catálogo, ordenadas alfabéticamente. */
    List<String> findCities();

    /** Identificadores de los gimnasios de la ciudad dada (coincidencia exacta). */
    List<UUID> findIdsByCity(String city);

    /**
     * Gimnasios paginados a distancia Haversine menor o igual a {@code radiusKm}
     * km del punto {@code (lat, lng)}, ordenados por cercanía. La búsqueda de
     * texto opcional restringe además nombre y dirección (case-insensitive).
     */
    GymPage<Gym> searchNearby(double lat, double lng, int radiusKm, String search, int page, int size);

    /** Identificadores de los gimnasios a distancia Haversine menor o igual a {@code radiusKm} km del punto. */
    List<UUID> findIdsWithinRadius(double lat, double lng, int radiusKm);
}
