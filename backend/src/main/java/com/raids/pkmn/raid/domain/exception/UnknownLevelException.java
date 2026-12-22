package com.raids.pkmn.raid.domain.exception;

/**
 * Excepción lanzada al crear una raid con una referencia inexistente de
 * nivel (change harden-pagination-and-exception-handling). Se mantiene en 400
 * (no 404) porque es una validación del cuerpo de la petición de creación.
 */
public class UnknownLevelException extends RuntimeException {

    public UnknownLevelException() {
        super("El nivel no existe");
    }
}
