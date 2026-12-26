package com.raids.pkmn.raid.adapter.out.streaming;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

import java.lang.reflect.Method;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Test unitario del listener de eventos de raid (change
 * add-backend-coverage-gate, hallazgo #13 del informe de revisión backend de
 * 2026-12-23): verifica la difusión al stream SSE y, por reflexión, que el
 * método conserva la semántica de difusión solo tras commit
 * (change fix-sse-events-after-commit). La garantía de fondo del
 * {@code AFTER_COMMIT} real la cubrieron los tests de integración del servicio;
 * este test blinda la anotación y la delegación.
 */
class RaidEventListenerTest {

    private final RaidEventStreamRegistry eventStream = mock(RaidEventStreamRegistry.class);
    private final RaidEventListener listener = new RaidEventListener(eventStream);

    @Test
    void onRaidEventBroadcastsToTheStream() {
        RaidEvent event = RaidEvent.attendanceChanged(UUID.randomUUID(), 4);

        listener.onRaidEvent(event);

        verify(eventStream).broadcast(event);
        verifyNoMoreInteractions(eventStream);
    }

    @Test
    void onRaidEventOnlyBroadcastsAfterCommitAndNeverOutsideTransactions() throws NoSuchMethodException {
        Method onRaidEvent = RaidEventListener.class.getMethod("onRaidEvent", RaidEvent.class);
        TransactionalEventListener annotation =
                onRaidEvent.getAnnotation(TransactionalEventListener.class);

        assertThat(annotation).isNotNull();
        assertThat(annotation.phase()).isEqualTo(TransactionPhase.AFTER_COMMIT);
        assertThat(annotation.fallbackExecution()).isFalse();
    }
}
