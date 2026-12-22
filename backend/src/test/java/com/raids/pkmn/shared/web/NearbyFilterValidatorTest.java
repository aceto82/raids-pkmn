package com.raids.pkmn.shared.web;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Test unitario de {@link NearbyFilterValidator}: los parámetros del filtro de
 * cercanía son all-or-nothing y el radio solo admite la lista blanca.
 */
class NearbyFilterValidatorTest {

    @Test
    void allNullMeansFilterInactiveAndIsValid() {
        assertThatCode(() -> NearbyFilterValidator.validate(null, null, null))
                .doesNotThrowAnyException();
    }

    @ParameterizedTest
    @ValueSource(ints = {10, 25, 40, 55})
    void completeFilterWithAllowedRadiusIsValid(int radiusKm) {
        assertThatCode(() -> NearbyFilterValidator.validate(7.06, -73.85, radiusKm))
                .doesNotThrowAnyException();
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 5, 30, 50, 100})
    void completeFilterWithDisallowedRadiusIsRejected(int radiusKm) {
        assertThatThrownBy(() -> NearbyFilterValidator.validate(7.06, -73.85, radiusKm))
                .isInstanceOf(InvalidQueryParameterException.class)
                .hasMessageContaining("radiusKm");
    }

    @Test
    void latitudeAloneIsRejected() {
        assertThatThrownBy(() -> NearbyFilterValidator.validate(7.06, null, null))
                .isInstanceOf(InvalidQueryParameterException.class)
                .hasMessageContaining("juntos");
    }

    @Test
    void latitudeAndLongitudeWithoutRadiusIsRejected() {
        assertThatThrownBy(() -> NearbyFilterValidator.validate(7.06, -73.85, null))
                .isInstanceOf(InvalidQueryParameterException.class)
                .hasMessageContaining("juntos");
    }

    @Test
    void longitudeAndRadiusWithoutLatitudeIsRejected() {
        assertThatThrownBy(() -> NearbyFilterValidator.validate(null, -73.85, 40))
                .isInstanceOf(InvalidQueryParameterException.class)
                .hasMessageContaining("juntos");
    }
}