package com.raids.pkmn.raid.application.port.out;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Puerto de salida del feature {@code raid} hacia el catálogo de gimnasios
 * (change decouple-raid-service): modela la capacidad que el caso de uso necesita
 * ("directorio de gimnasios"), no la tecnología de persistencia. Devuelve
 * {@link GymView}, view propia de {@code raid}, de modo que ni este puerto ni
 * {@code RaidService} conocen la entidad {@code Gym}. Implementado por
 * {@link com.raids.pkmn.raid.adapter.out.directory.GymDirectoryAdapter}, que delega en el
 * repositorio JPA del feature {@code gym} y mapea entidad → view.
 */
public interface GymDirectory {

    /** Indica si existe un gimnasio con el identificador dado. */
    boolean exists(UUID gymId);

    /** View del gimnasio con el identificador dado, si existe. */
    Optional<GymView> findById(UUID gymId);

    /**
     * Views de los gimnasios con los identificadores dados, indexadas por su id.
     * Los ids inexistentes simplemente no aparecen en el mapa.
     */
    Map<UUID, GymView> findAllByIds(Collection<UUID> gymIds);

    /** Identificadores de los gimnasios de la ciudad dada (coincidencia exacta). */
    List<UUID> findIdsByCity(String city);

    /**
     * Identificadores de los gimnasios a distancia Haversine menor o igual a
     * {@code radiusKm} km del punto {@code (lat, lng)} (filtro de cercanía de
     * raids, change add-geolocation-distance-filter).
     */
    List<UUID> findIdsWithinRadius(double lat, double lng, int radiusKm);
}
