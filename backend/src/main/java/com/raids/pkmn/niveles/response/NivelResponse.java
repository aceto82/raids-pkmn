package com.raids.pkmn.niveles.response;

import com.raids.pkmn.niveles.model.NivelInfoRecord;

/**
 * Respuesta JSON de un nivel de incursión.
 */
public record NivelResponse(Long id, Integer nivel, String descripcion, String icono) {

    public static NivelResponse from(NivelInfoRecord nivel) {
        return new NivelResponse(nivel.id(), nivel.nivel(), nivel.descripcion(), nivel.icono());
    }
}
