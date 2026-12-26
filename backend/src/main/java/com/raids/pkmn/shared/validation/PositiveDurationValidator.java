package com.raids.pkmn.shared.validation;

import java.time.Duration;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

/** Validador de {@link PositiveDuration}: {@code null} válido, resto estrictamente positivo. */
public class PositiveDurationValidator implements ConstraintValidator<PositiveDuration, Duration> {

    @Override
    public boolean isValid(Duration value, ConstraintValidatorContext context) {
        return value == null || value.isPositive();
    }
}
