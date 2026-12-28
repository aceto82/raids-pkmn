package com.raids.pkmn.user.adapter.out.persistence;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.raids.pkmn.user.domain.UserProfile;

/**
 * Repositorio Spring Data del perfil de usuario (change add-user-profile).
 * La clave primaria es el {@code sub} de Keycloak.
 */
public interface UserProfileJpaRepository extends JpaRepository<UserProfile, String> {

    /** Perfil asociado al {@code sub} de Keycloak dado, si existe. */
    Optional<UserProfile> findByKeycloakSubject(String keycloakSubject);
}
