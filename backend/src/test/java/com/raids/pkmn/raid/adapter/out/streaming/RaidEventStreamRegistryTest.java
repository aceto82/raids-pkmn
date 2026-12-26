package com.raids.pkmn.raid.adapter.out.streaming;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

import org.junit.jupiter.api.Test;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.raids.pkmn.raid.application.RaidDetailView;
import com.raids.pkmn.raid.application.port.out.PokemonView;
import com.raids.pkmn.raid.domain.Raid;

/**
 * Tests de {@link RaidEventStreamRegistry} (change add-raid-persistence-and-realtime,
 * task 3.1; heartbeat en change add-sse-heartbeat; entrega asíncrona, cola acotada
 * y evicción en change harden-sse-broadcast-backpressure): difusión a todos los
 * suscritos, heartbeat periódico, retiro de conexiones muertas, cola llena y límite
 * global. La entrega es asíncrona (escritor en thread virtual), así que la
 * verificación usa un helper de polling acotado por deadline, sin Awaitility.
 */
class RaidEventStreamRegistryTest {

    private static final long AWAIT_TIMEOUT_MILLIS = 2_000L;

    /** Registry con emitters espía para observar los envíos sin servidor real. */
    private static class SpyRegistry extends RaidEventStreamRegistry {
        final List<SseEmitter> created = new ArrayList<>();

        @Override
        protected SseEmitter createEmitter() {
            SseEmitter emitter = spy(new SseEmitter(0L));
            created.add(emitter);
            return emitter;
        }
    }

    /**
     * Polling acotado hasta que la condición se cumpla o expire el deadline.
     * Sustituye la verificación síncrona: el envío ocurre en el thread virtual de
     * la suscripción.
     */
    private static void awaitUntil(BooleanSupplier condition) {
        long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(AWAIT_TIMEOUT_MILLIS);
        while (System.nanoTime() < deadline) {
            if (condition.getAsBoolean()) {
                return;
            }
            Thread.onSpinWait();
        }
    }

    /** Espera activa de un envío en un emitter espía (hasta el deadline). */
    private static void awaitSend(SseEmitter emitter) {
        awaitUntil(() -> invocationCount(emitter) > 0);
    }

    /** Cantidad de llamadas a send() sobre un emitter espía. */
    private static long invocationCount(SseEmitter emitter) {
        return org.mockito.Mockito.mockingDetails(emitter).getInvocations().stream()
                .filter(invocation -> "send".equals(invocation.getMethod().getName()))
                .count();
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
        SpyRegistry registry = new SpyRegistry();
        SseEmitter first = registry.subscribe().orElseThrow();
        SseEmitter second = registry.subscribe().orElseThrow();
        assertThat(registry.subscriberCount()).isEqualTo(2);

        registry.broadcast(RaidEvent.created(detail()));

        awaitSend(first);
        awaitSend(second);
        verify(first).send(any(SseEmitter.SseEventBuilder.class));
        verify(second).send(any(SseEmitter.SseEventBuilder.class));
    }

    @Test
    void broadcastRemovesSubscribersWhoseSendFails() throws Exception {
        SpyRegistry registry = new SpyRegistry();
        SseEmitter healthy = registry.subscribe().orElseThrow();
        SseEmitter broken = registry.subscribe().orElseThrow();
        doThrow(new IllegalStateException("conexión caída")).when(broken)
                .send(any(SseEmitter.SseEventBuilder.class));

        registry.broadcast(RaidEvent.deleted(UUID.randomUUID()));

        awaitSend(healthy);
        // La evicción del roto ocurre en su thread de escritura tras el fallo de send.
        awaitUntil(() -> registry.subscriberCount() == 1);
        assertThat(registry.subscriberCount()).isEqualTo(1);
        verify(healthy).send(any(SseEmitter.SseEventBuilder.class));
    }

    @Test
    void broadcastWithoutSubscribersIsANoOp() {
        RaidEventStreamRegistry registry = new RaidEventStreamRegistry();

        registry.broadcast(RaidEvent.attendanceChanged(UUID.randomUUID(), 3));

        assertThat(registry.subscriberCount()).isZero();
    }

    @Test
    void heartbeatDeliversACommentToEverySubscriber() throws Exception {
        SpyRegistry registry = new SpyRegistry();
        SseEmitter first = registry.subscribe().orElseThrow();
        SseEmitter second = registry.subscribe().orElseThrow();

        registry.heartbeat();

        awaitSend(first);
        awaitSend(second);
        verify(first).send(any(SseEmitter.SseEventBuilder.class));
        verify(second).send(any(SseEmitter.SseEventBuilder.class));
        assertThat(registry.subscriberCount()).isEqualTo(2);
    }

    @Test
    void heartbeatRemovesSubscribersWhoseSendFails() throws Exception {
        SpyRegistry registry = new SpyRegistry();
        SseEmitter healthy = registry.subscribe().orElseThrow();
        SseEmitter broken = registry.subscribe().orElseThrow();
        doThrow(new IllegalStateException("conexión caída")).when(broken)
                .send(any(SseEmitter.SseEventBuilder.class));

        registry.heartbeat();

        awaitSend(healthy);
        awaitUntil(() -> registry.subscriberCount() == 1);
        assertThat(registry.subscriberCount()).isEqualTo(1);
        verify(healthy).send(any(SseEmitter.SseEventBuilder.class));
        // El emitter retirado deja de recibir heartbeats posteriores.
        registry.heartbeat();
        awaitQuietly();
        verify(broken, times(1)).send(any(SseEmitter.SseEventBuilder.class));
    }

    @Test
    void heartbeatWithoutSubscribersIsANoOp() {
        RaidEventStreamRegistry registry = new RaidEventStreamRegistry();

        registry.heartbeat();

        assertThat(registry.subscriberCount()).isZero();
    }

    /** Un suscriptor que no consume (cola llena) se evicta y los demás siguen recibiendo. */
    @Test
    void slowSubscriberWithFullQueueIsEvictedWhileOthersKeepReceiving() throws Exception {
        // Bloquear el escritor del lento en send (sin dreno), llenar su cola (cap 1)
        // y comprobar que la siguiente entrega lo evicta sin afectar al suscriptor sano.
        CountDownLatch sendEntered = new CountDownLatch(1);
        CountDownLatch releaseSend = new CountDownLatch(1);
        CapacitySpyRegistry registry = new CapacitySpyRegistry(1);
        SseEmitter slow = registry.subscribe().orElseThrow();
        doAnswer(invocation -> {
            sendEntered.countDown();
            releaseSend.await(AWAIT_TIMEOUT_MILLIS, TimeUnit.MILLISECONDS);
            return null;
        }).when(slow).send(any(SseEmitter.SseEventBuilder.class));

        // Primera entrega: la toma el writer del lento y se bloquea en send.
        registry.broadcast(RaidEvent.attendanceChanged(UUID.randomUUID(), 1));
        sendEntered.await(AWAIT_TIMEOUT_MILLIS, TimeUnit.MILLISECONDS);
        // Segunda entrega: la cola del lento está llena (capacidad 1) -> evicción.
        registry.broadcast(RaidEvent.attendanceChanged(UUID.randomUUID(), 2));

        awaitUntil(() -> registry.subscriberCount() == 1);
        assertThat(registry.subscriberCount()).isEqualTo(1);

        // El lento evictado ya no recibe nada más.
        registry.broadcast(RaidEvent.deleted(UUID.randomUUID()));
        releaseSend.countDown(); // liberar al writer bloqueado (ya evictado)
        awaitQuietly();
        verify(slow, times(1)).send(any(SseEmitter.SseEventBuilder.class));
    }

    /** El límite global rechaza la suscripción excedente sin crear conexión. */
    @Test
    void subscribeRejectsWhenGlobalLimitIsReached() {
        RaidEventStreamRegistry registry = new RaidEventStreamRegistry(new SseProperties(1, 1));

        assertThat(registry.subscribe()).isPresent();
        assertThat(registry.subscribe()).isEmpty();
        assertThat(registry.subscriberCount()).isEqualTo(1);
    }

    /** El evictado no vuelve a recibir nada. */
    @Test
    void evictedSubscriberStopsReceiving() throws Exception {
        CountDownLatch sendEntered = new CountDownLatch(1);
        CountDownLatch releaseSend = new CountDownLatch(1);
        CapacitySpyRegistry registry = new CapacitySpyRegistry(1);
        SseEmitter slow = registry.subscribe().orElseThrow();
        doAnswer(invocation -> {
            sendEntered.countDown();
            releaseSend.await(AWAIT_TIMEOUT_MILLIS, TimeUnit.MILLISECONDS);
            return null;
        }).when(slow).send(any(SseEmitter.SseEventBuilder.class));

        registry.broadcast(RaidEvent.attendanceChanged(UUID.randomUUID(), 1));
        sendEntered.await(AWAIT_TIMEOUT_MILLIS, TimeUnit.MILLISECONDS);
        // La cola (capacidad 1) recibe la segunda entrega y queda llena.
        registry.broadcast(RaidEvent.attendanceChanged(UUID.randomUUID(), 2));
        // La tercera oferta encuentra la cola llena y evicta al suscriptor de
        // inmediato, antes de que el escritor liberado pueda drenar la cola.
        registry.broadcast(RaidEvent.deleted(UUID.randomUUID()));
        awaitUntil(() -> registry.subscriberCount() == 0);

        // El escritor liberado ya no entrega nada más: la suscripción fue evictada.
        releaseSend.countDown();
        awaitQuietly();
        verify(slow, times(1)).send(any(SseEmitter.SseEventBuilder.class));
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

    /** SpyRegistry con capacidad de cola limitada (para evicción por cola llena). */
    private static class CapacitySpyRegistry extends RaidEventStreamRegistry {
        final List<SseEmitter> created = new ArrayList<>();

        private CapacitySpyRegistry(int queueCapacity) {
            this(queueCapacity, SseProperties.DEFAULT_MAX_SUBSCRIBERS);
        }

        private CapacitySpyRegistry(int queueCapacity, int maxSubscribers) {
            super(new SseProperties(queueCapacity, maxSubscribers));
        }

        @Override
        protected SseEmitter createEmitter() {
            SseEmitter emitter = spy(new SseEmitter(0L));
            created.add(emitter);
            return emitter;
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
