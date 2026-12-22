package com.raids.pkmn.raid.adapter.in.web;

import java.util.List;

/**
 * Respuesta JSON paginada de raids activas.
 *
 * @param content       raids de la página solicitada
 * @param totalPages    total de páginas para el tamaño solicitado
 * @param totalElements total de raids activas
 * @param pageNumber    número de página (base 0)
 * @param pageSize      tamaño de página solicitado
 */
public record RaidPageResponse(List<RaidResponse> content, int totalPages,
                               long totalElements, int pageNumber, int pageSize) {
}
