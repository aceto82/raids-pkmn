package com.raids.pkmn.raid.application.port.out;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.raids.pkmn.raid.domain.Raid;
import com.raids.pkmn.shared.pagination.Page;

/**
 * Puerto de salida de la aplicación hacia la persistencia de raids: capacidad
 * que los casos de uso necesitan, sin tecnología de persistencia. Implementado
 * por {@code RaidRepositoryAdapter} en {@code adapter/out/persistence} sobre el
 * repositorio Spring Data.
 */
public interface RaidRepository {

    /** Raid con el identificador dado, si existe. */
    Optional<Raid> findById(UUID id);

    /** Persiste una raid nueva o existente y devuelve la entidad guardada. */
    Raid save(Raid raid);

    /** Elimina la raid dada. */
    void delete(Raid raid);

    /**
     * Raids cuya hora establecida es posterior a {@code cutoff}, paginadas y
     * ordenadas por hora ascendente (empate por id), para el listado de activas.
     */
    Page<Raid> findByRaidTimeAfter(OffsetDateTime cutoff, int page, int size);

    /**
     * Como {@link #findByRaidTimeAfter}, restringido a los gimnasios dados: el
     * filtrado se aplica antes de paginar, de modo que los metadatos reflejen
     * únicamente el subconjunto filtrado.
     */
    Page<Raid> findByRaidTimeAfterAndGymIdIn(OffsetDateTime cutoff, Collection<UUID> gymIds,
                                                 int page, int size);

    /**
     * Raids activas de los gimnasios dados, sin paginar: el filtro de cercanía
     * ordena por distancia y pagina en la aplicación, así que necesita el
     * subconjunto completo.
     */
    List<Raid> findAllByRaidTimeAfterAndGymIdIn(OffsetDateTime cutoff, Collection<UUID> gymIds);

    /**
     * Serializa, dentro de la transacción actual, la comprobación del límite de
     * raids activas de {@code createdBy} frente a su inserción: peticiones
     * concurrentes del mismo usuario no pueden superar el máximo
     * (change harden-creation-limits-concurrency).
     */
    void lockCreationLimitForUser(String createdBy);

    /** Cantidad de raids de {@code createdBy} con hora posterior a {@code cutoff}. */
    long countByCreatedByAndRaidTimeAfter(String createdBy, OffsetDateTime cutoff);

    /**
     * Elimina las raids cuya hora establecida ocurrió antes de {@code cutoff}
     * (limpieza de retención acotada en memoria, change
     * fix-cleanup-expired-unbounded-load): la operación se resuelve en la base
     * de datos, sin cargar las raids expiradas. Devuelve las raids borradas.
     */
    long deleteByRaidTimeBefore(OffsetDateTime cutoff);
}
