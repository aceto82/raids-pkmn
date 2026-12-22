package com.raids.pkmn.raid.adapter.out.streaming;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * Registro de clientes conectados al stream SSE de raids
 * (change add-raid-persistence-and-realtime).
 *
 * Mantiene un {@link SseEmitter} por conexión y difunde los eventos a todos
 * los suscritos. Las conexiones muertas se retiran al completar, al fallar el
 * envío o al fallar el heartbeat periódico ({@link #heartbeat()}), que además
 * mantiene la conexión viva ante proxies intermedios. El volumen esperado es
 * bajo (app de comunidad), por lo que un registro en memoria es suficiente
 * para la instancia única del backend.
 */
@Component
public class RaidEventStreamRegistry {

    private static final Logger log = LoggerFactory.getLogger(RaidEventStreamRegistry.class);

    /** Intervalo entre heartbeats al stream SSE (ms). */
    static final long HEARTBEAT_INTERVAL_MILLIS = 30_000L;

    private final List<SseEmitter> emitters = new CopyOnWriteArrayList<>();

    /**
     * Registra un nuevo cliente y devuelve su emitter. El emitter no expira por
     * timeout (se crean con timeout 0): la reconexión la gestiona el cliente
     * (EventSource nativo) y la detección de conexiones muertas la hacen el
     * heartbeat y los fallos de envío.
     */
    public SseEmitter subscribe() {
        SseEmitter emitter = createEmitter();
        emitters.add(emitter);
        emitter.onCompletion(() -> emitters.remove(emitter));
        emitter.onError(ignored -> emitters.remove(emitter));
        return emitter;
    }

    /**
     * Envía un comentario heartbeat (ignorado por los clientes EventSource según
     * la especificación SSE) a todos los suscritos y retira los que fallen al
     * enviar (conexión caída). Así las conexiones muertas en silencio se
     * detectan aunque no ocurra ningún evento de dominio, y las conexiones
     * vivas no las cortan los proxies por inactividad.
     */
    @Scheduled(fixedDelay = HEARTBEAT_INTERVAL_MILLIS)
    public void heartbeat() {
        for (SseEmitter emitter : emitters) {
            try {
                emitter.send(SseEmitter.event().comment("hb"));
            } catch (Exception e) {
                log.debug("Fallo el heartbeat a un cliente SSE (conexión muerta); se retira del registro", e);
                emitters.remove(emitter);
            }
        }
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
                log.debug("Fallo el envío del evento {} a un cliente SSE (conexión muerta); se retira del registro",
                        event.type(), e);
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