package com.raids.pkmn.user.application.port.out;

import java.util.Optional;

import com.raids.pkmn.user.domain.UserProfile;

/**
 * Puerto de salida del feature {@code user} hacia la persistencia: modela la
 * capacidad que el caso de uso necesita (recuperar y guardar el perfil por el
 * {@code sub} de Keycloak), sin conocer Spring Data ni JPA. Devuelve el
 * agregado {@link UserProfile} propio. Implementado por
 * {@link com.raids.pkmn.user.adapter.out.persistence.UserProfileRepositoryAdapter}.
 */
public interface UserProfileRepository {

    /** Perfil asociado al {@code sub} de Keycloak dado, si existe. */
    Optional<UserProfile> findByKeycloakSubject(String keycloakSubject);

    /** Persiste el perfil (creación o actualización). */
    UserProfile save(UserProfile profile);
}
