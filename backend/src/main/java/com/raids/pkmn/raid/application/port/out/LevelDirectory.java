package com.raids.pkmn.raid.application.port.out;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Puerto de salida del feature {@code raid} hacia el catálogo de niveles de
 * incursión (change decouple-raid-service): modela la capacidad que el caso de
 * uso necesita ("directorio de niveles"), no la tecnología de persistencia.
 * Devuelve {@link LevelView}, view propia de {@code raid}, de modo que ni este
 * puerto ni {@code RaidService} conocen la entidad {@code Level}. Implementado por
 * {@link com.raids.pkmn.raid.adapter.out.directory.LevelDirectoryAdapter}, que delega en el
 * repositorio JPA del feature {@code level} y mapea entidad → view.
 */
public interface LevelDirectory {

    /** Indica si existe un nivel con el identificador dado. */
    boolean exists(UUID levelId);

    /** View del nivel con el identificador dado, si existe. */
    Optional<LevelView> findById(UUID levelId);

    /**
     * Views de los niveles con los identificadores dados, indexadas por su id.
     * Los ids inexistentes simplemente no aparecen en el mapa.
     */
    Map<UUID, LevelView> findAllByIds(Collection<UUID> levelIds);
}
