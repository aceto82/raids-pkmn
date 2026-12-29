package com.raids.pkmn.raid.adapter.in.web;

import org.springframework.http.MediaType;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.raids.pkmn.raid.application.port.out.RaidEventSink;

/**
 * Sink de entrada del stream SSE: traduce las entregas del registro
 * ({@link RaidEventSink}) a escrituras en un {@link SseEmitter}. Es el único
 * punto del backend que construye eventos SSE; la aplicación y el adapter de
 * streaming solo conocen el puerto.
 *
 * <p>Un fallo de escritura (conexión caída) se propaga como excepción: el
 * escritor del registro la trata como señal de evicción. El cierre de la
 * conexión registra {@code onCompletion}/{@code onError} para que la
 * desconexión del cliente retire la suscripción del registro.
 */
final class SseEmitterSink implements RaidEventSink {

    private final SseEmitter emitter;

    SseEmitterSink(SseEmitter emitter) {
        this.emitter = emitter;
    }

    @Override
    public void send(String eventName, Object data) {
        try {
            emitter.send(SseEmitter.event()
                    .name(eventName)
                    .data(data, MediaType.APPLICATION_JSON));
        } catch (Exception e) {
            throw new IllegalStateException("Fallo el envío al cliente SSE", e);
        }
    }

    @Override
    public void sendHeartbeat() {
        try {
            emitter.send(SseEmitter.event().comment("hb"));
        } catch (Exception e) {
            throw new IllegalStateException("Fallo el heartbeat al cliente SSE", e);
        }
    }

    @Override
    public void onDisconnect(Runnable handler) {
        emitter.onCompletion(handler);
        emitter.onError(ignored -> handler.run());
    }

    @Override
    public void close() {
        emitter.complete();
    }
}
