package com.raids.pkmn.raid.application.port.out;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;

/**
 * Puerto de salida del feature {@code raid} hacia el catálogo de Pokémon
 * (change decouple-raid-service, nivel N2): modela la capacidad que el caso de
 * uso necesita ("directorio de Pokémon" para los sprites del jefe), no la
 * tecnología del catálogo. Implementado por
 * {@link com.raids.pkmn.raid.adapter.out.directory.PokemonDirectoryAdapter}, que delega en
 * la aplicación de {@code pokemon} ({@code PokemonReadService}); {@code RaidService} solo ve esta abstracción y sus
 * {@link PokemonView}, con el vocabulario de {@code raid} ({@code int bossId}).
 */
public interface PokemonDirectory {

    /**
     * View del jefe con el id dado, si existe y trae sprites utilizables. El id
     * usa el vocabulario de {@code raid} ({@code bossId}); la conversión a
     * {@code Long} del catálogo pertenece al adapter.
     */
    Optional<PokemonView> findById(int bossId);

    /**
     * Views de los jefes con los ids dados, indexadas por {@code bossId},
     * resueltas en una sola pasada sobre el catálogo. Los ids inexistentes (o sin
     * sprites) simplemente no aparecen en el mapa.
     */
    Map<Integer, PokemonView> findAllByIds(Collection<Integer> bossIds);
}
