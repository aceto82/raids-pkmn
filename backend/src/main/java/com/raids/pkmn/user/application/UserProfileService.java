package com.raids.pkmn.user.application;

import java.time.Clock;
import java.time.OffsetDateTime;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.raids.pkmn.user.application.port.out.UserProfileRepository;
import com.raids.pkmn.user.domain.UserProfile;

/**
 * Servicio de aplicación del perfil del usuario autenticado (change
 * add-user-profile): lectura con perfil vacío cuando no hay registro y
 * escritura con upsert perezoso (el perfil se crea en la primera edición).
 * Depende solo del puerto de salida {@link UserProfileRepository} y de tipos
 * de dominio; la identidad llega como el {@code sub} de Keycloak resuelto por
 * el borde web.
 */
@Service
public class UserProfileService {

    private final UserProfileRepository userProfileRepository;
    private final Clock clock;

    public UserProfileService(UserProfileRepository userProfileRepository, Clock clock) {
        this.userProfileRepository = userProfileRepository;
        this.clock = clock;
    }

    /**
     * Perfil del usuario, o una vista vacía (campos {@code null}) si aún no
     * tiene registro. La lectura no persiste nada.
     */
    @Transactional(readOnly = true)
    public UserProfileView getProfile(String keycloakSubject) {
        return userProfileRepository.findByKeycloakSubject(keycloakSubject)
                .map(UserProfileService::toView)
                .orElseGet(() -> new UserProfileView(null, null));
    }

    /**
     * Actualiza el perfil con los valores del comando (reemplazo completo:
     * {@code null} deja el campo sin definir), creándolo en la primera
     * edición.
     */
    @Transactional
    public UserProfileView updateProfile(String keycloakSubject, UpdateUserProfileCommand command) {
        OffsetDateTime now = OffsetDateTime.now(clock);
        UserProfile profile = userProfileRepository.findByKeycloakSubject(keycloakSubject)
                .orElseGet(() -> new UserProfile(keycloakSubject, null, null, now));
        profile.update(command.preferredCity(), command.team(), now);
        return toView(userProfileRepository.save(profile));
    }

    private static UserProfileView toView(UserProfile profile) {
        return new UserProfileView(profile.getPreferredCity(), profile.getTeam());
    }
}
