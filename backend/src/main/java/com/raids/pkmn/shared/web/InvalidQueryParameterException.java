package com.raids.pkmn.shared.web;

/**
 * Parámetro de consulta inválido en el borde web (p. ej. los parámetros del
 * filtro de cercanía incompletos o con un radio fuera de la lista blanca).
 * {@link GlobalExceptionHandler} la traduce a HTTP 400 con su mensaje.
 */
public class InvalidQueryParameterException extends RuntimeException {

    public InvalidQueryParameterException(String message) {
        super(message);
    }
}