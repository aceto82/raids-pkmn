package com.raids.pkmn.user.adapter.in.web;

import jakarta.validation.Valid;

import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.raids.pkmn.user.application.UpdateUserProfileCommand;
import com.raids.pkmn.user.application.UserProfileService;
import com.raids.pkmn.user.domain.Team;

/**
 * API REST del perfil opcional del usuario autenticado (change
 * add-user-profile). La identidad sale exclusivamente de la sesión: el
 * {@code sub} del ID token OIDC se resuelve del principal autenticado y el
 * cuerpo de la petición no acepta ningún identificador de usuario, de modo que
 * no existe superficie de IDOR.
 */
@RestController
@RequestMapping("/api/v1/users")
public class UserProfileController {

    private final UserProfileService userProfileService;

    public UserProfileController(UserProfileService userProfileService) {
        this.userProfileService = userProfileService;
    }

    /**
     * Perfil del usuario autenticado. Si aún no tiene registro, responde 200
     * con ciudad y equipo sin definir y no persiste nada.
     */
    @GetMapping("/me")
    public UserProfileResponse me(Authentication authentication) {
        return UserProfileResponseAssembler.toResponse(
                userProfileService.getProfile(requireSubject(authentication)));
    }

    /**
     * Actualiza el perfil del usuario autenticado con reemplazo completo de los
     * dos campos opcionales; lo crea en la primera edición (upsert perezoso).
     */
    @PatchMapping("/me")
    public UserProfileResponse update(@Valid @RequestBody UserProfileUpdateRequest request,
            Authentication authentication) {
        return UserProfileResponseAssembler.toResponse(userProfileService.updateProfile(
                requireSubject(authentication), toCommand(request)));
    }

    /**
     * El {@code sub} del ID token OIDC: única clave estable del perfil. La
     * sesión es OIDC ({@code KeycloakOidcUserService}), así que el principal
     * autenticado siempre porta un {@link OidcUser}.
     */
    private static String requireSubject(Authentication authentication) {
        if (authentication.getPrincipal() instanceof OidcUser oidcUser) {
            String subject = oidcUser.getSubject();
            if (subject != null && !subject.isBlank()) {
                return subject;
            }
        }
        throw new IllegalStateException("La sesión autenticada no expone un sub OIDC");
    }

    private static UpdateUserProfileCommand toCommand(UserProfileUpdateRequest request) {
        Team team = request.team() == null ? null : Team.fromValue(request.team()).orElse(null);
        return new UpdateUserProfileCommand(request.preferredCity(), team);
    }
}