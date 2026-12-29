package com.raids.pkmn.raid.adapter.out.streaming;

import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.raids.pkmn.raid.application.port.out.RaidEventSink;
import com.raids.pkmn.raid.application.port.out.RaidEventStream;

/**
 * Registro de clientes conectados al stream SSE de raids
 * (change add-raid-persistence-and-realtime; cola acotada y escritores dedicados
 * en change harden-sse-broadcast-backpressure; puerto {@link RaidEventStream} en
 * change fix-raid-controller-stream-port).
 *
 * <p>Implementa {@link RaidEventStream}: la aplicación y el adapter de entrada
 * solo conocen el puerto, y este adapter es el dueño de la backpressure. Mantiene
 * una {@link Subscription} por conexión. Cada suscripción tiene una cola acotada
 * ({@link ArrayBlockingQueue}) y un escritor en thread virtual —el único que
 * entrega mensajes— de modo que la difusión y el heartbeat solo encolan y nunca
 * escriben en red: un cliente lento no retrasa a los demás ni bloquea la
 * operación que originó el evento ni el scheduler. La escritura en la conexión
 * la hace el {@link RaidEventSink} provisto por el adapter de entrada; una
 * excepción al entregar (conexión caída) evicta solo a esa suscripción.
 *
 * <p>La evicción de una suscripción es idempotente y la disparan cualquiera de:
 * fallo de entrega (conexión caída), cola llena porque el cliente no consume
 * (consumidor lento), o el callback de {@link RaidEventSink#onDisconnect}
 * ({@code onCompletion}/{@code onError} del emitter). Se retira del registro, se
 * cierra su conexión y se interrumpe su escritor. El heartbeat, además de
 * encolarse, mantiene la conexión viva ante proxies intermedios. El volumen
 * esperado es bajo (app de comunidad), por lo que un registro en memoria es
 * suficiente para la instancia única del backend.
 *
 * <p>Observabilidad (change add-backend-observability): expone un gauge de
 * suscriptores conectados ({@code raids.sse.subscribers}) ligado al contador de
 * altas/bajas ya existente y un contador de evicciones ({@code raids.sse.evictions}),
 * incrementado en el punto único de evicción idempotente. Sin etiquetas de alta
 * cardinalidad.
 */
@Component
public class RaidEventStreamRegistry implements RaidEventStream {

    private static final Logger log = LoggerFactory.getLogger(RaidEventStreamRegistry.class);

    /** Intervalo entre heartbeats al stream SSE (ms). */
    static final long HEARTBEAT_INTERVAL_MILLIS = 30_000L;

    private final List<Subscription> subscriptions = new CopyOnWriteArrayList<>();
    private final AtomicInteger subscriberCount = new AtomicInteger();
    private final SseProperties properties;
    private final Counter evictions;

    @Autowired
    public RaidEventStreamRegistry(SseProperties properties, MeterRegistry meterRegistry) {
        this.properties = properties;
        Gauge.builder("raids.sse.subscribers", subscriberCount, AtomicInteger::get)
                .description("Suscriptores SSE conectados al stream de raids")
                .register(meterRegistry);
        this.evictions = Counter.builder("raids.sse.evictions")
                .description("Suscripciones SSE evictadas (conexión caída, cola llena o desconexión)")
                .register(meterRegistry);
    }

    /** Constructor de defaults, para tests que construyen el registro sin contexto. */
    RaidEventStreamRegistry() {
        this(SseProperties.defaults(), new SimpleMeterRegistry());
    }

    /**
     * Registra un nuevo cliente y devuelve si fue admitido; {@code false} si ya
     * se alcanzó el límite global de suscriptores (el adapter de entrada responde
     * 503). La admisión es atómica respecto al límite: dos altas concurrentes no
     * lo superan. La conexión no expira por timeout: la reconexión la gestiona
     * el cliente (EventSource nativo) y las conexiones muertas o consumidoras
     * lentas las retira la evicción.
     */
    @Override
    public boolean subscribe(RaidEventSink sink) {
        synchronized (this) {
            if (subscriberCount.get() >= properties.maxSubscribers()) {
                return false;
            }
            subscriptions.add(new Subscription(sink));
            subscriberCount.incrementAndGet();
            return true;
        }
    }

    /**
     * Encola un comentario heartbeat (ignorado por los clientes EventSource según
     * la especificación SSE) a todos los suscritos. El comentario se encola en la
     * misma cola que los eventos de dominio, de modo que un suscriptor que no
     * consume se evicta igual que un cliente lento. Así las conexiones muertas en
     * silencio se detectan aunque no ocurra ningún evento de dominio, y las
     * conexiones vivas no las cortan los proxies por inactividad.
     */
    @Scheduled(fixedDelay = HEARTBEAT_INTERVAL_MILLIS)
    public void heartbeat() {
        for (Subscription subscription : subscriptions) {
            subscription.offer(new Heartbeat());
        }
    }

    /**
     * Encola el evento a todos los suscritos sin escribir en red: cada escritor
     * de la suscripción es el único que lo entrega. Un fallo de entrega (o una
     * cola llena) evicta solo a ese suscriptor.
     */
    public void broadcast(RaidEvent event) {
        for (Subscription subscription : subscriptions) {
            subscription.offer(new DomainEvent(event.type(), event.data()));
        }
    }

    /** Cantidad de clientes suscritos (para observabilidad y tests). */
    public int subscriberCount() {
        return subscriberCount.get();
    }

    /**
     * Mensaje encolado para una suscripción: conjunto cerrado de evento de
     * dominio y heartbeat. El escritor lo traduce a una entrega en el sink; el
     * registro nunca construye eventos SSE ni conoce el transporte.
     */
    private sealed interface Delivery permits DomainEvent, Heartbeat {
    }

    /** Evento de dominio con su nombre y payload serializable. */
    private record DomainEvent(String name, Object data) implements Delivery {
    }

    /** Comentario heartbeat. */
    private record Heartbeat() implements Delivery {
    }

    /**
     * Suscripción de un cliente: su sink, la cola acotada que recibe eventos y
     * heartbeats, y el escritor (thread virtual) que es el único llamante a las
     * entregas del sink. Un suscriptor cerrado queda inerte: sus ofertas se
     * ignoran y su escritor termina.
     */
    private final class Subscription {

        private final RaidEventSink sink;
        private final BlockingQueue<Delivery> queue;
        private final Thread writer;
        private final AtomicBoolean closed = new AtomicBoolean(false);

        private Subscription(RaidEventSink sink) {
            this.sink = sink;
            this.queue = new ArrayBlockingQueue<>(properties.queueCapacity());
            this.writer = Thread.ofVirtual().name("sse-writer").unstarted(this::run);
            this.sink.onDisconnect(this::evict);
            this.writer.start();
        }

        /**
         * Encola el mensaje para esta suscripción. Si la cola está llena (el
         * cliente no consume), se evicta al suscriptor y el mensaje se descarta:
         * nunca se descargan eventos de dominio en silencio para un cliente que
         * sigue conectado.
         */
        private void offer(Delivery message) {
            if (closed.get()) {
                return;
            }
            if (!queue.offer(message)) {
                log.debug("Cola de entrega llena ({}); se evicta un suscriptor que no consume",
                        properties.queueCapacity());
                evict();
            }
        }

        /**
         * Evicción idempotente: retira la suscripción del registro, cierra su
         * conexión, descarta lo encolado y detiene su escritor. La disparan el
         * fallo de entrega, la cola llena y el callback de {@code onDisconnect},
         * sea cual sea la primera en llegar.
         */
        private void evict() {
            if (!closed.compareAndSet(false, true)) {
                return;
            }
            subscriptions.remove(this);
            subscriberCount.decrementAndGet();
            evictions.increment();
            queue.clear();
            try {
                sink.close();
            } catch (Exception e) {
                log.debug("Fallo al cerrar la conexión de un suscriptor ya retirado", e);
            }
            writer.interrupt();
        }

        /**
         * Bucle del escritor: extrae de la cola y entrega en orden FIFO al sink.
         * Un fallo evicta la suscripción; la interrupción (evicción) lo detiene.
         * El estado {@code closed} se comprueba antes de cada entrega: aunque
         * {@code take()} ya haya devuelto un mensaje, si la suscripción se
         * evictó mientras el hilo se despertaba ya no se entrega.
         */
        private void run() {
            try {
                while (!Thread.currentThread().isInterrupted() && !closed.get()) {
                    Delivery message = queue.take();
                    if (closed.get()) {
                        return;
                    }
                    try {
                        switch (message) {
                            case DomainEvent event -> sink.send(event.name(), event.data());
                            case Heartbeat ignored -> sink.sendHeartbeat();
                        }
                    } catch (Exception e) {
                        log.debug("Fallo el envío a un cliente SSE (conexión caída); se evicta la suscripción", e);
                        evict();
                        return;
                    }
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }
}
