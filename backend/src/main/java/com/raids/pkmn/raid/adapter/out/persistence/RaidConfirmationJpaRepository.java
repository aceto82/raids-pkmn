package com.raids.pkmn.raid.adapter.out.persistence;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.raids.pkmn.raid.domain.RaidConfirmation;
import com.raids.pkmn.raid.domain.RaidConfirmationId;

/**
 * Repositorio Spring Data de confirmaciones de asistencia
 * (change add-raid-persistence-and-realtime).
 */
public interface RaidConfirmationJpaRepository extends JpaRepository<RaidConfirmation, RaidConfirmationId> {

    /** Confirmaciones de un conjunto de raids (agregación de conteos en el servicio). */
    List<RaidConfirmation> findByRaidIdIn(Collection<UUID> raidIds);

    /** Confirmaciones de un usuario dentro de un conjunto de raids (marcar "yo confirmé"). */
    List<RaidConfirmation> findByRaidIdInAndUsername(Collection<UUID> raidIds, String username);

    boolean existsByRaidIdAndUsername(UUID raidId, String username);

    /** Cantidad de confirmaciones de una raid (suman sobre initial_confirmed). */
    long countByRaidId(UUID raidId);

    /** Quita la confirmación de un usuario en una raid; idempotente si no existía. */
    long deleteByRaidIdAndUsername(UUID raidId, String username);

    /**
     * Inserta la confirmación solo si no existe ya, de forma atómica
     * ({@code ON CONFLICT (raid_id, username) DO NOTHING} sobre la PK compuesta).
     * Devuelve las filas insertadas: 1 si se insertó, 0 si el usuario ya había
     * confirmado. Existe para que {@code RaidService.confirm} no dependa de un
     * check-then-act ({@code existsByRaidIdAndUsername} + {@code save}), que bajo
     * confirmaciones concurrentes del mismo usuario violaba la PK y devolvía 500
     * en vez del 200 idempotente (hallazgo B4, change fix-confirm-race-condition).
     *
     * Específico de PostgreSQL (el proyecto ya lo es: migraciones Flyway,
     * Testcontainers y tipos {@code TIMESTAMPTZ}); el slice H2 de
     * {@code RaidRepositoryTest} no soporta {@code ON CONFLICT}, de modo que este
     * método se prueba contra PostgreSQL efímero.
     *
     * La única {@code DataIntegrityViolationException} posible al ejecutar esta
     * sentencia es la violación de la FK de {@code raid_id} (la raid fue borrada
     * entre la comprobación de actividad y el insert): el conflicto de PK ya lo
     * absorbe {@code ON CONFLICT}. {@code RaidService.confirm} la traduce a 404.
     */
    @Modifying
    @Query(value = """
            INSERT INTO raid_confirmation (raid_id, username, confirmed_at)
            VALUES (:raidId, :username, :confirmedAt)
            ON CONFLICT (raid_id, username) DO NOTHING
            """, nativeQuery = true)
    int insertIfAbsent(UUID raidId, String username, OffsetDateTime confirmedAt);

    /**
     * Elimina todas las confirmaciones de las raids cuya hora establecida ocurrió
     * antes de {@code cutoff} (limpieza de retención, change
     * fix-cleanup-expired-unbounded-load). La subconsulta sobre {@code raid_time}
     * resuelve el borrado dentro de la base de datos: la aplicación no materializa
     * los ids expirados.
     */
    @Modifying
    @Query("delete from RaidConfirmation c where c.raidId in "
            + "(select r.id from Raid r where r.raidTime < :cutoff)")
    long deleteByRaidTimeBefore(@Param("cutoff") OffsetDateTime cutoff);

    /** Elimina todas las confirmaciones de una raid (borrado por el creador). */
    long deleteByRaidId(UUID raidId);
}