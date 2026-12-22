package com.raids.pkmn.gym.domain;

/**
 * Estado de un gimnasio: solo los {@link #ACTIVO} son visibles en el catálogo
 * público. Los gyms creados por usuarios nacen {@link #PENDIENTE} hasta que un
 * administrador los aprueba.
 */
public enum GymStatus {
    PENDIENTE,
    ACTIVO,
    INACTIVO
}
