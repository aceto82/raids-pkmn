package com.raids.pkmn.raid.application.port.out;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

import com.raids.pkmn.raid.domain.RaidConfirmation;

/**
 * Puerto de salida de la aplicación hacia la persistencia de confirmaciones de
 * asistencia: capacidad que los casos de uso necesitan, sin tecnología de
 * persistencia. Implementado por {@code RaidConfirmationRepositoryAdapter} en
 * {@code adapter/out/persistence}.
 */
public interface RaidConfirmationRepository {

    /** Confirmaciones de un conjunto de raids. */
    List<RaidConfirmation> findByRaidIdIn(Collection<UUID> raidIds);

    /** Confirmaciones de un usuario dentro de un conjunto de raids. */
    List<RaidConfirmation> findByRaidIdInAndUsername(Collection<UUID> raidIds, String username);

    /** Indica si el usuario ya confirmó asistencia a la raid. */
    boolean existsByRaidIdAndUsername(UUID raidId, String username);

    /** Cantidad de confirmaciones de una raid. */
    long countByRaidId(UUID raidId);

    /** Quita la confirmación de un usuario en una raid; idempotente si no existía. */
    long deleteByRaidIdAndUsername(UUID raidId, String username);

    /**
     * Inserta la confirmación solo si no existe ya, de forma atómica. Devuelve
     * las filas insertadas: 1 si se insertó, 0 si el usuario ya había confirmado.
     */
    int insertIfAbsent(UUID raidId, String username, OffsetDateTime confirmedAt);

    /**
     * Elimina todas las confirmaciones de las raids cuya hora establecida
     * ocurrió antes de {@code cutoff}, filtrado en la base de datos sin cargar
     * las raids expiradas (limpieza de retención acotada en memoria, change
     * fix-cleanup-expired-unbounded-load). Devuelve las filas eliminadas.
     */
    long deleteByRaidTimeBefore(OffsetDateTime cutoff);

    /** Elimina todas las confirmaciones de una raid. */
    long deleteByRaidId(UUID raidId);
}
