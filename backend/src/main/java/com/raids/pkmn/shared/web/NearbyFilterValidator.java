package com.raids.pkmn.shared.web;

import java.util.Set;

/**
 * Validación común de los parámetros del filtro de cercanía
 * ({@code lat}, {@code lng}, {@code radiusKm}) en el borde web: los tres son
 * all-or-nothing y el radio solo acepta una lista blanca de valores. Las
 * coordenadas se validan con Bean Validation ({@code @DecimalMin}/
 * {@code @DecimalMax}) sobre los parámetros del controller.
 */
public final class NearbyFilterValidator {

    /** Radios aceptados por la API, en kilómetros. */
    public static final Set<Integer> ALLOWED_RADII_KM = Set.of(10, 25, 40, 55);

    private NearbyFilterValidator() {
    }

    /**
     * Valida el filtro de cercanía. {@code null} en los tres parámetros
     * significa "filtro inactivo" y es válido.
     *
     * @throws InvalidQueryParameterException si el filtro está incompleto o el
     *         radio no pertenece a la lista blanca.
     */
    public static void validate(Double latitude, Double longitude, Integer radiusKm) {
        boolean anyPresent = latitude != null || longitude != null || radiusKm != null;
        boolean allPresent = latitude != null && longitude != null && radiusKm != null;
        if (anyPresent && !allPresent) {
            throw new InvalidQueryParameterException(
                    "lat, lng y radiusKm deben enviarse juntos");
        }
        if (allPresent && !ALLOWED_RADII_KM.contains(radiusKm)) {
            throw new InvalidQueryParameterException(
                    "radiusKm solo acepta los valores 10, 25, 40 y 55");
        }
    }
}