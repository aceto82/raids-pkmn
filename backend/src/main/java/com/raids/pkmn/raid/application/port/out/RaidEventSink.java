package com.raids.pkmn.raid.application.port.out;

/**
 * Sumidero de eventos de un suscriptor del stream SSE: el adapter de entrada
 * lo implementa sobre su transporte (p. ej. un emitter SSE) y el
 * adapter de streaming le entrega los eventos y heartbeats de forma asíncrona.
 * Las excepciones al enviar indican una conexión caída y motivan la evicción
 * de la suscripción; el registry nunca escribe en red por su cuenta.
 */
public interface RaidEventSink {

    /**
     * Entrega un evento de dominio con su nombre (p. ej. {@code raid_created})
     * y su payload serializable a JSON.
     */
    void send(String eventName, Object data);

    /**
     * Entrega un comentario heartbeat (ignorados por los clientes
     * {@code EventSource} según la especificación SSE), en la misma cola que
     * los eventos de dominio.
     */
    void sendHeartbeat();

    /**
     * Registra el callback que el registry invoca cuando la conexión se cierra
     * (fin natural, error de transporte o evicción), para retirar la
     * suscripción del registro de forma idempotente.
     */
    void onDisconnect(Runnable handler);

    /**
     * Cierra la conexión del suscriptor. Lo usa la evicción del registry para
     * retirar a un cliente lento o muerto; disparar el cierre también invoca
     * los callbacks registrados en {@link #onDisconnect}.
     */
    void close();
}
