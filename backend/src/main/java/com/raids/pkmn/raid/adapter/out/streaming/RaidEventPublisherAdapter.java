package com.raids.pkmn.raid.adapter.out.streaming;

import java.util.UUID;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import com.raids.pkmn.raid.application.RaidDetailView;
import com.raids.pkmn.raid.application.port.out.RaidEventPublisher;

/**
 * Adapter de {@link RaidEventPublisher} sobre {@link ApplicationEventPublisher}:
 * traduce cada publicación de la aplicación a un {@link RaidEvent}, que
 * {@link RaidEventListener} difunde al stream SSE solo tras el commit de la
 * transacción que lo originó.
 */
@Component
public class RaidEventPublisherAdapter implements RaidEventPublisher {

    private final ApplicationEventPublisher eventPublisher;

    public RaidEventPublisherAdapter(ApplicationEventPublisher eventPublisher) {
        this.eventPublisher = eventPublisher;
    }

    @Override
    public void publishCreated(RaidDetailView detail) {
        eventPublisher.publishEvent(RaidEvent.created(detail));
    }

    @Override
    public void publishAttendanceChanged(UUID raidId, int confirmedCount) {
        eventPublisher.publishEvent(RaidEvent.attendanceChanged(raidId, confirmedCount));
    }

    @Override
    public void publishDeleted(UUID raidId) {
        eventPublisher.publishEvent(RaidEvent.deleted(raidId));
    }
}
