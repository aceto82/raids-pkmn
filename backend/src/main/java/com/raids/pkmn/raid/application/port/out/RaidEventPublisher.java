package com.raids.pkmn.raid.application.port.out;

import java.util.UUID;

import com.raids.pkmn.raid.application.RaidDetailView;

/**
 * Puerto de salida de la aplicación hacia la difusión de eventos de raid: los
 * casos de uso publican cambios y el adapter de streaming los difunde tras el
 * commit de la transacción. La aplicación no conoce el mecanismo de eventos de
 * Spring ni el stream SSE.
 */
public interface RaidEventPublisher {

    /** Publica el evento de raid creada con su representación completa. */
    void publishCreated(RaidDetailView detail);

    /** Publica un cambio en el conteo de confirmados de una raid. */
    void publishAttendanceChanged(UUID raidId, int confirmedCount);

    /** Publica el evento de raid eliminada. */
    void publishDeleted(UUID raidId);
}
