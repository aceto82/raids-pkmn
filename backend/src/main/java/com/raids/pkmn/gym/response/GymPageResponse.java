package com.raids.pkmn.gym.response;

import org.springframework.data.domain.Page;

import java.util.List;

public record GymPageResponse(
    List<GymResponse> content,
    int totalPages,
    long totalElements,
    int pageNumber,
    int pageSize
) {
    public static GymPageResponse from(Page<GymResponse> page) {
        return new GymPageResponse(
            page.getContent(),
            page.getTotalPages(),
            page.getTotalElements(),
            page.getNumber(),
            page.getSize()
        );
    }
}
