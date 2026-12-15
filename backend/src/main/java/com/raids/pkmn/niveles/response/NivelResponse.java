package com.raids.pkmn.niveles.response;

import java.util.UUID;

import com.raids.pkmn.niveles.entity.Nivel;

/**
 * Respuesta JSON de un nivel de incursión.
 */
public record NivelResponse(UUID id, String descripcion, String icono, String estado) {

    public static NivelResponse from(Nivel nivel) {
        return new NivelResponse(nivel.getId(), nivel.getDescripcion(), nivel.getIcono(), nivel.getEstado());
    }
}