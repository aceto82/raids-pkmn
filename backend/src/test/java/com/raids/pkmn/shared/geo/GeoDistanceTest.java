package com.raids.pkmn.shared.geo;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/**
 * Test unitario de {@link GeoDistance}: validez de la fórmula de Haversine
 * contra distancias conocidas, simetría y redondeo a 1 decimal.
 */
class GeoDistanceTest {

    @Test
    void samePointIsZeroKilometers() {
        assertThat(GeoDistance.kilometersBetween(7.06396, -73.83995, 7.06396, -73.83995))
                .isZero();
    }

    @Test
    void oneDegreeOfLongitudeAtEquatorIsAbout111Kilometers() {
        double kilometers = GeoDistance.kilometersBetween(0, 0, 0, 1);

        assertThat(kilometers).isCloseTo(111.19, org.assertj.core.data.Offset.offset(0.5));
    }

    @Test
    void knownPairOfSeededGymsIsAbout1Point8Kilometers() {
        // "A M D I S" (7.06396, -73.83995) y "Armadillos" (7.06111, -73.85597),
        // dos gimnasios sembrados de Barrancabermeja.
        double kilometers = GeoDistance.kilometersBetween(7.06396, -73.83995, 7.06111, -73.85597);

        assertThat(kilometers).isCloseTo(1.8, org.assertj.core.data.Offset.offset(0.1));
    }

    @Test
    void distanceIsSymmetric() {
        double a = GeoDistance.kilometersBetween(7.06396, -73.83995, 4.60971, -74.08175);
        double b = GeoDistance.kilometersBetween(4.60971, -74.08175, 7.06396, -73.83995);

        assertThat(a).isEqualTo(b);
    }

    @Test
    void antipodalPointsAreHalfCircumference() {
        double kilometers = GeoDistance.kilometersBetween(0, 0, 0, 180);

        assertThat(kilometers).isCloseTo(Math.PI * GeoDistance.EARTH_RADIUS_KM,
                org.assertj.core.data.Offset.offset(1.0));
    }

    @Test
    void roundToTenthsKeepsOneDecimal() {
        assertThat(GeoDistance.roundToTenths(1.796)).isEqualTo(1.8);
        assertThat(GeoDistance.roundToTenths(1.794)).isEqualTo(1.8);
        assertThat(GeoDistance.roundToTenths(0.04)).isEqualTo(0.0);
    }
}