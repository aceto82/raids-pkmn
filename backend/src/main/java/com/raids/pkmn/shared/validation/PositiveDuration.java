package com.raids.pkmn.shared.validation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

/**
 * Equivalente Jakarta de {@code @Positive} para {@link java.time.Duration}: la duración
 * anotada debe ser estrictamente positiva. El {@code @Positive} de Jakarta solo acepta
 * tipos numéricos (Hibernate Validator lanza HV000030 con {@code Duration}), de ahí esta
 * restricción propia (change harden-configuration-properties-validation).
 *
 * <p>Una duración {@code null} es válida: la obligatoriedad se expresa con
 * {@code @NotNull} en la misma propiedad.
 */
@Documented
@Constraint(validatedBy = PositiveDurationValidator.class)
@Target({ ElementType.METHOD, ElementType.FIELD, ElementType.PARAMETER, ElementType.TYPE_USE })
@Retention(RetentionPolicy.RUNTIME)
public @interface PositiveDuration {

    String message() default "debe ser una duración positiva";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
