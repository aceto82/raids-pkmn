package com.raids.pkmn.user.adapter.out.persistence;

import java.util.Optional;

import org.springframework.stereotype.Component;

import com.raids.pkmn.user.application.port.out.UserProfileRepository;
import com.raids.pkmn.user.domain.UserProfile;

/**
 * Adapter de {@link UserProfileRepository} sobre el repositorio Spring Data
 * {@link UserProfileJpaRepository}: única clase de la aplicación de
 * persistencia que conoce Spring Data para el perfil de usuario.
 */
@Component
public class UserProfileRepositoryAdapter implements UserProfileRepository {

    private final UserProfileJpaRepository userProfileJpaRepository;

    public UserProfileRepositoryAdapter(UserProfileJpaRepository userProfileJpaRepository) {
        this.userProfileJpaRepository = userProfileJpaRepository;
    }

    @Override
    public Optional<UserProfile> findByKeycloakSubject(String keycloakSubject) {
        return userProfileJpaRepository.findByKeycloakSubject(keycloakSubject);
    }

    @Override
    public UserProfile save(UserProfile profile) {
        return userProfileJpaRepository.save(profile);
    }
}
