package com.raids.pkmn.level.application.port.out;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.raids.pkmn.level.domain.Level;

/**
 * Puerto de salida del feature {@code level} hacia la persistencia: modela la
 * capacidad que el caso de uso necesita (el catálogo activo de niveles), sin
 * conocer Spring Data ni JPA. Todas las consultas devuelven solo niveles con
 * estado activo. Devuelve el agregado {@link Level}. Implementado por
 * {@link com.raids.pkmn.level.adapter.out.persistence.LevelRepositoryAdapter}.
 */
public interface LevelRepository {

    /** Niveles de incursión con estado activo, en el orden del catálogo. */
    List<Level> findActiveLevels();

    /**
     * Indica si existe un nivel activo con el identificador dado. Los niveles
     * inactivos se tratan como inexistentes.
     */
    boolean exists(UUID id);

    /**
     * Nivel activo con el identificador dado, si existe. Los niveles inactivos
     * se tratan como inexistentes.
     */
    Optional<Level> findById(UUID id);

    /**
     * Niveles activos con los identificadores dados. Los ids inexistentes o con
     * estado inactivo simplemente no aparecen en el resultado.
     */
    List<Level> findActiveByIds(Collection<UUID> ids);
}
