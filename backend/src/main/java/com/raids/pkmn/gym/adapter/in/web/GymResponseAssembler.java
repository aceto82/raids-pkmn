package com.raids.pkmn.gym.adapter.in.web;

import com.raids.pkmn.gym.application.GymPage;
import com.raids.pkmn.gym.application.GymView;

/**
 * Mapeo de las vistas de aplicación ({@link GymView}) a los DTOs de respuesta
 * de la API.
 */
public final class GymResponseAssembler {

    private GymResponseAssembler() {
    }

    public static GymResponse toResponse(GymView view) {
        return new GymResponse(view.id(), view.name(), view.address(), view.city(), view.coordinates(),
                view.distanceKm(), view.status(), view.createdBy(), view.createdAt());
    }

    public static GymPageResponse toPageResponse(GymPage<GymView> page) {
        return new GymPageResponse(
                page.content().stream().map(GymResponseAssembler::toResponse).toList(),
                page.totalPages(), page.totalElements(), page.page(), page.size());
    }
}
