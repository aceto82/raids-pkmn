package com.raids.pkmn.raid.application.port.out;

/**
 * Puerto de salida de la aplicación hacia el stream de eventos SSE de raids:
 * el adapter de entrada abre suscripciones a través de este puerto y el
 * adapter de streaming las difunde. La aplicación no conoce el mecanismo SSE
 * ni el tipo de transporte: el emitter vive en el adapter de entrada.
 */
public interface RaidEventStream {

    /**
     * Suscribe un sink al stream. Devuelve {@code true} si la suscripción fue
     * admitida; {@code false} si ya se alcanzó el límite global de
     * suscriptores, sin crear ninguna conexión nueva (el adapter de entrada
     * responde entonces 503 y el cliente reconecta con su backoff).
     */
    boolean subscribe(RaidEventSink sink);
}
