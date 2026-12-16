package com.raids.pkmn.raid.service;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * Registro de clientes conectados al stream SSE de raids
 * (change add-raid-persistence-and-realtime).
 *
 * Mantiene un {@link SseEmitter} por conexión y difunde los eventos a todos
 * los suscritos. Las conexiones muertas se retiran al completar, expirar o
 * fallar el envío. El volumen esperado es bajo (app de comunidad), por lo que
 * un registro en memoria es suficiente para la instancia única del backend.
 */
@Component
public class RaidEventStreamRegistry {

    private final List<SseEmitter> emitters = new CopyOnWriteArrayList<>();

    /**
     * Registra un nuevo cliente y devuelve su emitter. El emitter no expira por
     * timeout: la reconexión la gestiona el cliente (EventSource nativo).
     */
    public SseEmitter subscribe() {
        SseEmitter emitter = createEmitter();
        emitters.add(emitter);
        emitter.onCompletion(() -> emitters.remove(emitter));
        emitter.onTimeout(() -> {
            emitters.remove(emitter);
            emitter.complete();
        });
        emitter.onError(ignored -> emitters.remove(emitter));
        return emitter;
    }

    /**
     * Difunde el evento a todos los clientes conectados; retira los que fallen
     * al enviar (conexión caída).
     */
    public void broadcast(RaidEvent event) {
        for (SseEmitter emitter : emitters) {
            try {
                emitter.send(SseEmitter.event()
                        .name(event.type())
                        .data(event.data(), MediaType.APPLICATION_JSON));
            } catch (Exception e) {
                emitters.remove(emitter);
            }
        }
    }

    /** Cantidad de clientes suscritos (para observabilidad y tests). */
    public int subscriberCount() {
        return emitters.size();
    }

    /**
     * Fábrica de emitters separada para poder sustituirlos en tests (spy).
     */
    protected SseEmitter createEmitter() {
        return new SseEmitter(0L);
    }
}