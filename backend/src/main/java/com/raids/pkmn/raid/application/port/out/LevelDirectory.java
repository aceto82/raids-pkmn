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
 * {@code LevelReadService} del feature {@code level} y mapea su view → view. Las tres
 * capacidades resuelven solo niveles con estado activo: un nivel inactivo es
 * indistinguible de uno inexistente.
 */
public interface LevelDirectory {

    /**
     * Indica si existe un nivel activo con el identificador dado. Los niveles
     * inactivos se tratan como inexistentes.
     */
    boolean exists(UUID levelId);

    /**
     * View del nivel activo con el identificador dado, si existe. Los niveles
     * inactivos se tratan como inexistentes.
     */
    Optional<LevelView> findById(UUID levelId);

    /**
     * Views de los niveles activos con los identificadores dados, indexadas por su
     * id. Los ids inexistentes o inactivos simplemente no aparecen en el mapa.
     */
    Map<UUID, LevelView> findAllByIds(Collection<UUID> levelIds);
}
