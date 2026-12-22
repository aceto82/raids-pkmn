package com.raids.pkmn.raid.application;

import java.util.List;

import com.raids.pkmn.raid.application.port.out.GymView;
import com.raids.pkmn.raid.application.port.out.LevelView;
import com.raids.pkmn.raid.application.port.out.PokemonView;
import com.raids.pkmn.raid.domain.Raid;

/**
 * Vista de salida de la aplicación para una raid: el agregado con los datos
 * dependientes ya resueltos (gimnasio, nivel y pokémon del jefe) y los datos
 * derivados para el usuario actual. No conoce tipos web: el adapter de entrada
 * la mapea a {@code RaidResponse} y el de streaming a su payload de cable.
 *
 * @param raid           agregado de la raid
 * @param gym            gimnasio donde se juega, si se pudo resolver
 * @param level          nivel de la raid, si se pudo resolver
 * @param pokemon        datos de sprite del jefe, si se pudo resolver
 * @param bossTypes      tipos del jefe (desagregados del CSV de persistencia)
 * @param confirmedCount confirmados registrados al publicar más los de la app
 * @param confirmedByMe  si el usuario actual confirmó asistencia
 * @param canDelete      si el usuario actual es el creador de la raid
 * @param distanceKm     distancia en km (1 decimal) desde el punto del filtro de
 *                       cercanía; {@code null} cuando la vista no proviene de un
 *                       listado filtrado por radio
 */
public record RaidDetailView(
        Raid raid,
        GymView gym,
        LevelView level,
        PokemonView pokemon,
        List<String> bossTypes,
        int confirmedCount,
        boolean confirmedByMe,
        boolean canDelete,
        Double distanceKm) {
}
