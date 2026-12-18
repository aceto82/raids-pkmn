package com.raids.pkmn.raid.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.raids.pkmn.raid.response.RaidResponse;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * Tests de {@link RaidEventStreamRegistry} (change add-raid-persistence-and-realtime,
 * task 3.1; heartbeat en change add-sse-heartbeat): difusión a todos los suscritos,
 * heartbeat periódico y retiro de conexiones muertas.
 */
class RaidEventStreamRegistryTest {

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

    @Test
    void broadcastDeliversTheEventToEverySubscriber() throws Exception {
        SpyRegistry registry = new SpyRegistry();
        SseEmitter first = registry.subscribe();
        SseEmitter second = registry.subscribe();
        assertThat(registry.subscriberCount()).isEqualTo(2);

        registry.broadcast(RaidEvent.created(null));

        verify(first).send(any(SseEmitter.SseEventBuilder.class));
        verify(second).send(any(SseEmitter.SseEventBuilder.class));
    }

    @Test
    void broadcastRemovesSubscribersWhoseSendFails() throws Exception {
        SpyRegistry registry = new SpyRegistry();
        SseEmitter healthy = registry.subscribe();
        SseEmitter broken = registry.subscribe();
        doThrow(new IllegalStateException("conexión caída")).when(broken)
                .send(any(SseEmitter.SseEventBuilder.class));

        registry.broadcast(RaidEvent.deleted(UUID.randomUUID()));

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
        SseEmitter first = registry.subscribe();
        SseEmitter second = registry.subscribe();

        registry.heartbeat();

        verify(first).send(any(SseEmitter.SseEventBuilder.class));
        verify(second).send(any(SseEmitter.SseEventBuilder.class));
        assertThat(registry.subscriberCount()).isEqualTo(2);
    }

    @Test
    void heartbeatRemovesSubscribersWhoseSendFails() throws Exception {
        SpyRegistry registry = new SpyRegistry();
        SseEmitter healthy = registry.subscribe();
        SseEmitter broken = registry.subscribe();
        doThrow(new IllegalStateException("conexión caída")).when(broken)
                .send(any(SseEmitter.SseEventBuilder.class));

        registry.heartbeat();

        assertThat(registry.subscriberCount()).isEqualTo(1);
        verify(healthy).send(any(SseEmitter.SseEventBuilder.class));
        // El emitter retirado deja de recibir heartbeats posteriores.
        registry.heartbeat();
        verify(broken, times(1)).send(any(SseEmitter.SseEventBuilder.class));
    }

    @Test
    void heartbeatWithoutSubscribersIsANoOp() {
        RaidEventStreamRegistry registry = new RaidEventStreamRegistry();

        registry.heartbeat();

        assertThat(registry.subscriberCount()).isZero();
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

        RaidResponse raid = mock(RaidResponse.class);
        RaidEvent created = RaidEvent.created(raid);
        assertThat(created.type()).isEqualTo("raid_created");
        assertThat(created.data()).isSameAs(raid);
        assertThat(created).isInstanceOf(RaidEvent.Created.class);
    }
}