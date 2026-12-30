package com.raids.pkmn.raid.adapter.out.streaming;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import com.raids.pkmn.raid.application.RaidDetailView;
import com.raids.pkmn.raid.application.port.out.RaidEventSink;
import com.raids.pkmn.raid.application.port.out.PokemonView;
import com.raids.pkmn.raid.domain.Raid;

/**
 * Tests de {@link RaidEventStreamRegistry} (change add-raid-persistence-and-realtime,
 * task 3.1; heartbeat en change add-sse-heartbeat; entrega asíncrona, cola acotada
 * y evicción en change harden-sse-broadcast-backpressure; sinks en change
 * fix-raid-controller-stream-port): difusión a todos los suscritos, heartbeat
 * periódico, retiro de conexiones muertas, cola llena y límite global. La entrega
 * es asíncrona (escritor en thread virtual), así que la verificación usa un
 * helper de polling acotado por deadline, sin Awaitility. Los sinks falsos
 * registran las entregas y pueden fallar o bloquear a demanda, en equivalencia
 * al spy de emitter anterior.
 */
class RaidEventStreamRegistryTest {

    /** Deadline holgado para condiciones asíncronas: un runner de CI cargado puede
     *  retrasar la planificación de los writers virtuales segundos enteros. */
    private static final long AWAIT_TIMEOUT_MILLIS = 5_000L;

    /**
     * Polling acotado hasta que la condición se cumpla o expire el deadline.
     * Sustituye la verificación síncrona: el envío ocurre en el thread virtual de
     * la suscripción. Devuelve si la condición se llegó a cumplir; el llamante la
     * afirma, porque un timeout silencioso encadenaba un estado incoherente en vez
     * de fallar donde nació la carrera (flake de CI del test de evicción).
     */
    private static boolean awaitUntil(BooleanSupplier condition) {
        long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(AWAIT_TIMEOUT_MILLIS);
        while (System.nanoTime() < deadline) {
            if (condition.getAsBoolean()) {
                return true;
            }
            Thread.onSpinWait();
        }
        return false;
    }

    /** Ceda el hilo brevemente para dar oportunidad a los escritores de procesar. */
    private static void awaitQuietly() {
        try {
            Thread.sleep(150L);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @Test
    void broadcastDeliversTheEventToEverySubscriber() throws Exception {
        RaidEventStreamRegistry registry = new RaidEventStreamRegistry();
        FakeSink first = new FakeSink();
        FakeSink second = new FakeSink();
        assertThat(registry.subscribe(first)).isTrue();
        assertThat(registry.subscribe(second)).isTrue();
        assertThat(registry.subscriberCount()).isEqualTo(2);

        registry.broadcast(RaidEvent.created(detail()));

        assertThat(awaitUntil(() -> first.sendCount.get() > 0 && second.sendCount.get() > 0))
                .as("ambos suscriptores reciben el evento")
                .isTrue();
        assertThat(first.received).containsExactly("raid_created");
        assertThat(second.received).containsExactly("raid_created");
    }

    @Test
    void broadcastRemovesSubscribersWhoseSendFails() throws Exception {
        RaidEventStreamRegistry registry = new RaidEventStreamRegistry();
        FakeSink healthy = new FakeSink();
        FakeSink broken = new FakeSink();
        broken.failOnSend = true;
        registry.subscribe(healthy);
        registry.subscribe(broken);

        registry.broadcast(RaidEvent.deleted(UUID.randomUUID()));

        assertThat(awaitUntil(() -> healthy.sendCount.get() > 0))
                .as("el suscriptor sano recibe el evento")
                .isTrue();
        // La evicción del roto ocurre en su thread de escritura tras el fallo.
        assertThat(awaitUntil(() -> registry.subscriberCount() == 1))
                .as("el suscriptor roto es evictado")
                .isTrue();
        assertThat(registry.subscriberCount()).isEqualTo(1);
        assertThat(healthy.received).containsExactly("raid_deleted");
    }

    @Test
    void broadcastWithoutSubscribersIsANoOp() {
        RaidEventStreamRegistry registry = new RaidEventStreamRegistry();

        registry.broadcast(RaidEvent.attendanceChanged(UUID.randomUUID(), 3));

        assertThat(registry.subscriberCount()).isZero();
    }

    @Test
    void heartbeatDeliversACommentToEverySubscriber() throws Exception {
        RaidEventStreamRegistry registry = new RaidEventStreamRegistry();
        FakeSink first = new FakeSink();
        FakeSink second = new FakeSink();
        registry.subscribe(first);
        registry.subscribe(second);

        registry.heartbeat();

        assertThat(awaitUntil(() -> first.sendCount.get() > 0 && second.sendCount.get() > 0))
                .as("ambos suscriptores reciben el heartbeat")
                .isTrue();
        assertThat(first.received).containsExactly("heartbeat");
        assertThat(second.received).containsExactly("heartbeat");
        assertThat(registry.subscriberCount()).isEqualTo(2);
    }

    @Test
    void heartbeatRemovesSubscribersWhoseSendFails() throws Exception {
        RaidEventStreamRegistry registry = new RaidEventStreamRegistry();
        FakeSink healthy = new FakeSink();
        FakeSink broken = new FakeSink();
        broken.failOnSend = true;
        registry.subscribe(healthy);
        registry.subscribe(broken);

        registry.heartbeat();

        assertThat(awaitUntil(() -> healthy.sendCount.get() > 0))
                .as("el suscriptor sano recibe el heartbeat")
                .isTrue();
        assertThat(awaitUntil(() -> registry.subscriberCount() == 1))
                .as("el suscriptor roto es evictado")
                .isTrue();
        assertThat(registry.subscriberCount()).isEqualTo(1);
        // El suscriptor retirado deja de recibir heartbeats posteriores.
        registry.heartbeat();
        awaitQuietly();
        assertThat(broken.sendCount.get()).isEqualTo(1);
        assertThat(healthy.sendCount.get()).isEqualTo(2);
    }

    @Test
    void heartbeatWithoutSubscribersIsANoOp() {
        RaidEventStreamRegistry registry = new RaidEventStreamRegistry();

        registry.heartbeat();

        assertThat(registry.subscriberCount()).isZero();
    }

    /** Un suscriptor que no consume (cola llena) se evicta sin afectar a los demás. */
    @Test
    void slowSubscriberWithFullQueueIsEvictedWhileOthersKeepReceiving() throws Exception {
        // Bloquear el escritor del lento en la entrega (sin dreno), llenar su cola
        // (cap 1) y comprobar que la siguiente entrega lo evicta.
        BlockingSink slow = new BlockingSink();
        FakeSink healthy = new FakeSink();
        RaidEventStreamRegistry registry = new RaidEventStreamRegistry(
                new SseProperties(1, SseProperties.DEFAULT_MAX_SUBSCRIBERS),
                new SimpleMeterRegistry());
        registry.subscribe(slow);
        registry.subscribe(healthy);

        // Primera entrega: la toma el writer del lento y se bloquea en la entrega.
        registry.broadcast(RaidEvent.attendanceChanged(UUID.randomUUID(), 1));
        assertThat(slow.sendEntered.await(AWAIT_TIMEOUT_MILLIS, TimeUnit.MILLISECONDS))
                .as("el writer del lento entra en la entrega")
                .isTrue();
        // La cola de TODOS los suscriptores tiene la misma capacidad (1): afirmar el
        // drenaje del sano antes de cada difusión garantiza que la oferta siguiente
        // lo encuentre con la cola libre. Sin esta sincronización, un writer virtual
        // retrasado por el scheduler del runner llenaba su cola y evictaba al sano
        // (flake de CI: el lento terminaba recibiendo todo).
        assertThat(awaitUntil(() -> healthy.sendCount.get() == 1))
                .as("el sano drena la primera entrega")
                .isTrue();
        // Segunda entrega: llena la cola del lento (capacidad 1), que ya no drena.
        registry.broadcast(RaidEvent.attendanceChanged(UUID.randomUUID(), 2));
        assertThat(awaitUntil(() -> healthy.sendCount.get() == 2))
                .as("el sano drena la segunda entrega")
                .isTrue();
        // Tercera entrega: la cola del lento está llena -> evicción; el sano sigue.
        registry.broadcast(RaidEvent.deleted(UUID.randomUUID()));

        // La evicción por cola llena es síncrona dentro de la difusión.
        assertThat(awaitUntil(() -> registry.subscriberCount() == 1))
                .as("el lento es evictado por cola llena")
                .isTrue();
        assertThat(registry.subscriberCount()).isEqualTo(1);
        assertThat(awaitUntil(() -> healthy.sendCount.get() == 3))
                .as("el sano sigue recibiendo tras la evicción")
                .isTrue();

        // El lento evictado ya no recibe nada más.
        slow.release.countDown(); // liberar al writer bloqueado (ya evictado)
        awaitQuietly();
        assertThat(slow.sendCount.get()).isEqualTo(1);
        assertThat(healthy.received).containsExactly(
                "raid_attendance_changed", "raid_attendance_changed", "raid_deleted");
    }

    /** El límite global rechaza la suscripción excedente sin crear conexión. */
    @Test
    void subscribeRejectsWhenGlobalLimitIsReached() {
        RaidEventStreamRegistry registry =
                new RaidEventStreamRegistry(new SseProperties(1, 1), new SimpleMeterRegistry());

        assertThat(registry.subscribe(new FakeSink())).isTrue();
        assertThat(registry.subscribe(new FakeSink())).isFalse();
        assertThat(registry.subscriberCount()).isEqualTo(1);
    }

    /** El evictado no vuelve a recibir nada. */
    @Test
    void evictedSubscriberStopsReceiving() throws Exception {
        BlockingSink slow = new BlockingSink();
        RaidEventStreamRegistry registry = new RaidEventStreamRegistry(
                new SseProperties(1, SseProperties.DEFAULT_MAX_SUBSCRIBERS),
                new SimpleMeterRegistry());
        registry.subscribe(slow);

        registry.broadcast(RaidEvent.attendanceChanged(UUID.randomUUID(), 1));
        assertThat(slow.sendEntered.await(AWAIT_TIMEOUT_MILLIS, TimeUnit.MILLISECONDS))
                .as("el writer del lento entra en la entrega")
                .isTrue();
        // La cola (capacidad 1) recibe la segunda entrega y queda llena.
        registry.broadcast(RaidEvent.attendanceChanged(UUID.randomUUID(), 2));
        // La tercera oferta encuentra la cola llena y evicta al suscriptor de
        // inmediato, antes de que el escritor liberado pueda drenar la cola.
        registry.broadcast(RaidEvent.deleted(UUID.randomUUID()));
        assertThat(awaitUntil(() -> registry.subscriberCount() == 0))
                .as("el suscriptor único es evictado por cola llena")
                .isTrue();

        // El escritor liberado ya no entrega nada más: la suscripción fue evictada.
        slow.release.countDown();
        awaitQuietly();
        assertThat(slow.sendCount.get()).isEqualTo(1);
    }

    /**
     * Métricas SSE (change add-backend-observability, task 4.1, spec
     * backend-observability): el gauge sigue al número de suscriptores conectados
     * y la evicción incrementa el contador.
     */
    @Test
    void metricsTrackSubscriberGaugeAndEvictionCounter() throws Exception {
        SimpleMeterRegistry meterRegistry = new SimpleMeterRegistry();
        RaidEventStreamRegistry registry =
                new RaidEventStreamRegistry(SseProperties.defaults(), meterRegistry);
        FakeSink healthy = new FakeSink();
        FakeSink broken = new FakeSink();
        broken.failOnSend = true;
        registry.subscribe(healthy);
        registry.subscribe(broken);

        assertThat(meterRegistry.get("raids.sse.subscribers").gauge().value()).isEqualTo(2.0);

        registry.broadcast(RaidEvent.deleted(UUID.randomUUID()));
        // La evicción del sink roto ocurre en su thread de escritura tras el fallo.
        assertThat(awaitUntil(() -> registry.subscriberCount() == 1))
                .as("el sink roto es evictado")
                .isTrue();

        assertThat(meterRegistry.get("raids.sse.subscribers").gauge().value()).isEqualTo(1.0);
        assertThat(meterRegistry.get("raids.sse.evictions").counter().count()).isEqualTo(1.0);
    }

    @Test
    void eventCarriesTypeAndPayload() {
        UUID raidId = UUID.randomUUID();

        RaidEvent attendance = RaidEvent.attendanceChanged(raidId, 7);
        assertThat(attendance.type()).isEqualTo("raid_attendance_changed");
        // data() devuelve this: el payload serializado son los componentes del record.
        assertThat(attendance.data()).isSameAs(attendance);
        assertThat(attendance).isInstanceOfSatisfying(RaidEvent.AttendanceChanged.class,
                changed -> {
                    assertThat(changed.raidId()).isEqualTo(raidId);
                    assertThat(changed.confirmedCount()).isEqualTo(7);
                });

        RaidEvent deleted = RaidEvent.deleted(raidId);
        assertThat(deleted.type()).isEqualTo("raid_deleted");
        assertThat(deleted.data()).isSameAs(deleted);
        assertThat(deleted).isInstanceOfSatisfying(RaidEvent.Deleted.class,
                removed -> assertThat(removed.raidId()).isEqualTo(raidId));

        RaidDetailView detail = detail();
        RaidEvent created = RaidEvent.created(detail);
        assertThat(created.type()).isEqualTo("raid_created");
        assertThat(created.data()).isInstanceOfSatisfying(RaidSsePayload.class, payload -> {
            assertThat(payload.id()).isEqualTo(detail.raid().getId());
            assertThat(payload.bossName()).isEqualTo("Mewtwo");
            assertThat(payload.confirmedCount()).isEqualTo(2);
            assertThat(payload.sprites().frontDefault()).isEqualTo("https://sprite/front.png");
        });
        assertThat(created).isInstanceOf(RaidEvent.Created.class);
    }

    /** Sink falso que registra las entregas; puede fallar a demanda. */
    private static class FakeSink implements RaidEventSink {
        final List<String> received = new CopyOnWriteArrayList<>();
        final AtomicInteger sendCount = new AtomicInteger();
        volatile boolean failOnSend = false;
        private Runnable disconnectHandler;

        @Override
        public void send(String eventName, Object data) {
            sendCount.incrementAndGet();
            if (failOnSend) {
                throw new IllegalStateException("conexión caída");
            }
            received.add(eventName);
        }

        @Override
        public void sendHeartbeat() {
            sendCount.incrementAndGet();
            if (failOnSend) {
                throw new IllegalStateException("conexión caída");
            }
            received.add("heartbeat");
        }

        @Override
        public void onDisconnect(Runnable handler) {
            this.disconnectHandler = handler;
        }

        @Override
        public void close() {
            if (disconnectHandler != null) {
                disconnectHandler.run();
            }
        }
    }

    /**
     * Sink cuya entrega se bloquea hasta liberarla (simula un cliente lento). El
     * bloqueo no caduca: solo {@code release} o la interrupción de la evicción lo
     * terminan. Un {@code await} acotado por wall-clock se auto-liberaba cuando el
     * runner de CI iba cargado y el writer seguía drenando la cola, rompiendo el
     * escenario de evicción (flake de CI).
     */
    private static class BlockingSink implements RaidEventSink {
        final CountDownLatch sendEntered = new CountDownLatch(1);
        final CountDownLatch release = new CountDownLatch(1);
        final AtomicInteger sendCount = new AtomicInteger();
        private Runnable disconnectHandler;

        @Override
        public void send(String eventName, Object data) {
            sendCount.incrementAndGet();
            sendEntered.countDown();
            try {
                release.await();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        @Override
        public void sendHeartbeat() {
            send("heartbeat", null);
        }

        @Override
        public void onDisconnect(Runnable handler) {
            this.disconnectHandler = handler;
        }

        @Override
        public void close() {
            if (disconnectHandler != null) {
                disconnectHandler.run();
            }
        }
    }

    private static RaidDetailView detail() {
        UUID raidId = UUID.randomUUID();
        Raid raid = new Raid(raidId, UUID.randomUUID(), "ana", 150, "Mewtwo",
                List.of("psychic", "fighting"), false, true, UUID.randomUUID(), "yellow", false, 1, 2,
                OffsetDateTime.now().plusHours(1), OffsetDateTime.now());
        return new RaidDetailView(raid, null, null,
                new PokemonView("https://sprite/front.png", "https://sprite/shiny.png"),
                List.of("psychic", "fighting"), 2, false, true, null);
    }
}
