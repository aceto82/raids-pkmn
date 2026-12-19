package com.raids.pkmn.raid.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Job de limpieza de la retención de raids (change add-raid-persistence-and-realtime).
 *
 * Cada hora elimina las raids cuya hora establecida ocurrió hace más de 24
 * horas, junto con sus confirmaciones. La inactivación a los 20 minutos no
 * requiere job: el listado solo consulta raids activas. La primera ejecución
 * ocurre una hora después del arranque ({@code initialDelay}): no hay barrido
 * inmediato en cada arranque (change higiene-menores-backend).
 */
@Component
public class RaidCleanupJob {

    private static final Logger log = LoggerFactory.getLogger(RaidCleanupJob.class);

    private static final long ONE_HOUR_MILLIS = 60L * 60L * 1000L;

    private final RaidService raidService;

    public RaidCleanupJob(RaidService raidService) {
        this.raidService = raidService;
    }

    @Scheduled(fixedRate = ONE_HOUR_MILLIS, initialDelay = ONE_HOUR_MILLIS)
    public void cleanupExpiredRaids() {
        int removed = raidService.cleanupExpired();
        if (removed > 0) {
            log.info("Limpieza de retención: {} raids expiradas eliminadas", removed);
        }
    }
}