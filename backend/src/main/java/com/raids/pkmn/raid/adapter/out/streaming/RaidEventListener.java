package com.raids.pkmn.raid.adapter.out.streaming;

import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Puente entre los eventos de raid publicados por {@link RaidWriteService} y el stream
 * SSE (change fix-sse-events-after-commit, hallazgo B3 del informe de revisión):
 * reenvía al registro cada evento únicamente <strong>tras el commit exitoso</strong>
 * de la transacción que lo originó, de modo que una operación revertida no deja
 * eventos fantasma en los clientes conectados.
 *
 * El payload del evento se construye dentro de la transacción (snapshot inmutable);
 * la difusión ocurre después, cuando el cambio ya es permanente.
 *
 * {@code fallbackExecution} se queda en su default {@code false}: un evento
 * publicado fuera de una transacción activa se descarta. Todos los puntos de
 * publicación actuales son transaccionales; un futuro punto fuera de transacción
 * debería activar {@code fallbackExecution} o publicarse dentro de una.
 */
@Component
public class RaidEventListener {

    private final RaidEventStreamRegistry eventStream;

    public RaidEventListener(RaidEventStreamRegistry eventStream) {
        this.eventStream = eventStream;
    }

    /**
     * Difunde al stream SSE el evento de raid publicado dentro de una transacción,
     * solo si esa transacción llega a commit.
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onRaidEvent(RaidEvent event) {
        eventStream.broadcast(event);
    }
}