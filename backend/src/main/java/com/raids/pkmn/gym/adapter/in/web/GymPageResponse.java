package com.raids.pkmn.gym.adapter.in.web;

import java.util.List;

/**
 * Respuesta JSON paginada de gimnasios con sus metadatos.
 */
public record GymPageResponse(List<GymResponse> content, int totalPages,
                              long totalElements, int pageNumber, int pageSize) {
}
