package com.raids.pkmn.shared.geo;

/**
 * Utilidad pura de distancia geográfica: distancia ortodrómica entre dos
 * puntos con la fórmula de Haversine sobre una esfera de radio 6371 km
 * (error del modelo esférico &lt;0.5%, irrelevante a los radios de la API).
 * La misma fórmula se replica en la consulta JPQL de {@code GymJpaRepository}
 * para que el orden/filtrado en SQL y el {@code distanceKm} mostrado sean
 * consistentes.
 */
public final class GeoDistance {

    /** Radio medio de la Tierra en kilómetros. */
    public static final double EARTH_RADIUS_KM = 6371.0;

    private GeoDistance() {
    }

    /**
     * Distancia en kilómetros entre dos puntos esféricos (grados decimales).
     * Simétrica: {@code kilometersBetween(a, b, c, d) == kilometersBetween(c, d, a, b)}.
     */
    public static double kilometersBetween(double latitude1, double longitude1,
                                            double latitude2, double longitude2) {
        double sinDeltaLat = Math.sin(Math.toRadians(latitude2 - latitude1) / 2);
        double sinDeltaLng = Math.sin(Math.toRadians(longitude2 - longitude1) / 2);
        double a = sinDeltaLat * sinDeltaLat
                + Math.cos(Math.toRadians(latitude1)) * Math.cos(Math.toRadians(latitude2))
                * sinDeltaLng * sinDeltaLng;
        // El recorte a 1 protege contra errores de redondeo que lleven sqrt(a)
        // ligeramente por encima de 1 (asin fuera de dominio).
        return 2 * EARTH_RADIUS_KM * Math.asin(Math.min(1.0, Math.sqrt(a)));
    }

    /** Distancia en kilómetros redondeada a 1 decimal (valor mostrado en la API). */
    public static double roundToTenths(double kilometers) {
        return Math.round(kilometers * 10) / 10.0;
    }
}