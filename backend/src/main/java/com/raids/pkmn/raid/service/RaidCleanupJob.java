package com.raids.pkmn.raid.service;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Job de limpieza de la retención de raids (change add-raid-persistence-and-realtime).
 *
 * Cada hora elimina las raids cuya hora establecida ocurrió hace más de 24
 * horas, junto con sus confirmaciones. La inactivación a los 20 minutos no
 * requiere job: el listado solo consulta raids activas.
 */
@Component
public class RaidCleanupJob {

    private static final long ONE_HOUR_MILLIS = 60L * 60L * 1000L;

    private final RaidService raidService;

    public RaidCleanupJob(RaidService raidService) {
        this.raidService = raidService;
    }

    @Scheduled(fixedRate = ONE_HOUR_MILLIS)
    public void cleanupExpiredRaids() {
        raidService.cleanupExpired();
    }
}