package com.raids.pkmn.raid.adapter.out.streaming;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.Min;

/**
 * Configuración tipada del stream SSE de raids (change
 * harden-sse-broadcast-backpressure).
 *
 * <p>Bindea {@code app.sse.*} desde {@code application.yml}. La cola acota la
 * entrega por suscriptor: si el cliente no consume, se le desconecta (ver
 * {@link RaidEventStreamRegistry}); el límite global acota cuántas conexiones
 * simultáneas admite la instancia única del registro.
 *
 * @param queueCapacity capacidad de la cola de entrega de cada suscriptor
 *     (mensajes encolados sin entregar); mínimo 1
 * @param maxSubscribers máximo de suscriptores simultáneos admitidos; al
 *     alcanzarse, abrir el stream responde 503; mínimo 1
 */
@Validated
@ConfigurationProperties(prefix = "app.sse")
public record SseProperties(
        @Min(1) int queueCapacity,
        @Min(1) int maxSubscribers) {

    /** Default de la cola por suscriptor (design D1/D2 del change). */
    public static final int DEFAULT_QUEUE_CAPACITY = 32;

    /** Default del límite global de suscriptores (design D4 del change). */
    public static final int DEFAULT_MAX_SUBSCRIBERS = 500;

    /**
     * Propiedades con los defaults del design, para el caso de tests que
     * construyen el registro directamente sin contexto de Spring.
     */
    public static SseProperties defaults() {
        return new SseProperties(DEFAULT_QUEUE_CAPACITY, DEFAULT_MAX_SUBSCRIBERS);
    }
}
