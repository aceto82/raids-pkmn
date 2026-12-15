package com.raids.pkmn.gym.response;

import java.util.List;

import org.springframework.data.domain.Page;

import com.raids.pkmn.gym.entity.Gym;

/**
 * Respuesta JSON paginada de gimnasios con sus metadatos.
 */
public record GymPageResponse(List<GymResponse> content, int totalPages,
                              long totalElements, int pageNumber, int pageSize) {

    public static GymPageResponse from(Page<Gym> page) {
        return new GymPageResponse(
                page.getContent().stream().map(GymResponse::from).toList(),
                page.getTotalPages(),
                page.getTotalElements(),
                page.getNumber(),
                page.getSize());
    }
}