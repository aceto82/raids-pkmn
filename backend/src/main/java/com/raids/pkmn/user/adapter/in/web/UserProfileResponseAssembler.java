package com.raids.pkmn.user.adapter.in.web;

import com.raids.pkmn.user.application.UserProfileView;

/**
 * Mapeo de la vista de aplicación ({@link UserProfileView}) al DTO de
 * respuesta de la API del perfil (change add-user-profile).
 */
public final class UserProfileResponseAssembler {

    private UserProfileResponseAssembler() {
    }

    public static UserProfileResponse toResponse(UserProfileView view) {
        return new UserProfileResponse(view.preferredCity(), view.team());
    }
}