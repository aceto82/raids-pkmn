package com.raids.pkmn.gym.domain.exception;

/**
 * Excepción lanzada cuando un usuario supera el límite diario de creación de
 * gimnasios (change gym-moderation-backend). Se traduce a 429.
 */
public class GymDailyLimitExceededException extends RuntimeException {

    public GymDailyLimitExceededException(int maxPerDay) {
        super("Alcanzaste el máximo de " + maxPerDay + " gimnasios por día");
    }
}
