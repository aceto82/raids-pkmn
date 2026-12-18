package com.raids.pkmn.raid.response;

import java.util.List;

import org.springframework.data.domain.Page;

/**
 * Respuesta JSON paginada de raids activas con sus metadatos, con el mismo
 * shape plano que {@code GymPageResponse} (change unify-naming-and-harden-raids).
 */
public record RaidPageResponse(List<RaidResponse> content, int totalPages,
                               long totalElements, int pageNumber, int pageSize) {

    public static RaidPageResponse from(Page<RaidResponse> page) {
        return new RaidPageResponse(
                page.getContent(),
                page.getTotalPages(),
                page.getTotalElements(),
                page.getNumber(),
                page.getSize());
    }
}