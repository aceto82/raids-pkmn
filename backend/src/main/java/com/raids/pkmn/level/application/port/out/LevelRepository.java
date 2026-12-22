package com.raids.pkmn.level.application.port.out;

import java.util.List;

import com.raids.pkmn.level.domain.Level;

/**
 * Puerto de salida del feature {@code level} hacia la persistencia: modela la
 * capacidad que el caso de uso necesita (el catálogo activo de niveles), sin
 * conocer Spring Data ni JPA. Devuelve el agregado {@link Level}. Implementado
 * por {@link com.raids.pkmn.level.adapter.out.persistence.LevelRepositoryAdapter}.
 */
public interface LevelRepository {

    /** Niveles de incursión con estado activo, en el orden del catálogo. */
    List<Level> findActiveLevels();
}
