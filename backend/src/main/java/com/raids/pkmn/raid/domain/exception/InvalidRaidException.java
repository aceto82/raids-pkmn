package com.raids.pkmn.raid.domain.exception;

/**
 * Excepción lanzada cuando los datos de una raid incumplen sus invariantes de
 * dominio (referencias y campos obligatorios ausentes, rangos fuera de los
 * permitidos, longitudes por encima de los límites de persistencia o tipos de
 * jefe malformados) (change add-domain-invariants-raid-gym). El
 * {@code GlobalExceptionHandler} la traduce a HTTP 400 con su mensaje.
 */
public class InvalidRaidException extends RuntimeException {

    public InvalidRaidException(String message) {
        super(message);
    }
}
