package com.raids.pkmn.raid.application;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.raids.pkmn.raid.application.port.out.GymDirectory;
import com.raids.pkmn.raid.application.port.out.GymView;
import com.raids.pkmn.raid.application.port.out.LevelDirectory;
import com.raids.pkmn.raid.application.port.out.LevelView;
import com.raids.pkmn.raid.application.port.out.PokemonDirectory;
import com.raids.pkmn.raid.application.port.out.PokemonView;
import com.raids.pkmn.raid.application.port.out.RaidConfirmationRepository;
import com.raids.pkmn.shared.pagination.Page;
import com.raids.pkmn.raid.application.port.out.RaidRepository;
import com.raids.pkmn.raid.domain.Raid;
import com.raids.pkmn.raid.domain.RaidConfirmation;
import com.raids.pkmn.raid.domain.RaidSchedule;
import com.raids.pkmn.raid.domain.exception.RaidNotFoundException;
import com.raids.pkmn.shared.geo.GeoDistance;

/**
 * Servicio de aplicación de lectura de raids: lista las activas paginadas,
 * resolviendo en lote gimnasios, niveles, sprites del jefe y conteos de
 * confirmados solo sobre el contenido de la página.
 */
@Service
public class RaidReadService {

    private final RaidRepository raidRepository;
    private final RaidConfirmationRepository confirmationRepository;
    private final GymDirectory gymDirectory;
    private final LevelDirectory levelDirectory;
    private final PokemonDirectory pokemonDirectory;
    private final Clock clock;

    public RaidReadService(RaidRepository raidRepository,
                           RaidConfirmationRepository confirmationRepository,
                           GymDirectory gymDirectory,
                           LevelDirectory levelDirectory,
                           PokemonDirectory pokemonDirectory,
                           Clock clock) {
        this.raidRepository = raidRepository;
        this.confirmationRepository = confirmationRepository;
        this.gymDirectory = gymDirectory;
        this.levelDirectory = levelDirectory;
        this.pokemonDirectory = pokemonDirectory;
        this.clock = clock;
    }

    /**
     * Raids activas (hora establecida + 20 minutos posterior a {@code now})
     * paginadas en servidor, con los datos de gimnasio, nivel y sprite del jefe
     * resueltos en lote solo sobre el contenido de la página y el conteo de
     * confirmados marcado para el usuario actual.
     */
    @Transactional(readOnly = true)
    public Page<RaidDetailView> listActive(String username, int page, int size) {
        return listActive(username, null, page, size);
    }

    /**
     * Como {@link #listActive(String, int, int)}, restringido opcionalmente a las
     * raids cuyo gimnasio pertenece a {@code city}. El filtrado se resuelve antes
     * de paginar (ids de gimnasio de la ciudad vía {@link GymDirectory}), de modo
     * que los metadatos reflejen únicamente el subconjunto filtrado.
     */
    @Transactional(readOnly = true)
    public Page<RaidDetailView> listActive(String username, String city, int page, int size) {
        OffsetDateTime now = OffsetDateTime.now(clock);
        OffsetDateTime cutoff = now.minus(RaidSchedule.ACTIVE_WINDOW);
        Page<Raid> raids;
        if (city == null || city.isBlank()) {
            raids = raidRepository.findByRaidTimeAfter(cutoff, page, size);
        } else {
            List<UUID> gymIds = gymDirectory.findIdsByCity(city);
            if (gymIds.isEmpty()) {
                return new Page<>(List.of(), page, size, 0, 0);
            }
            raids = raidRepository.findByRaidTimeAfterAndGymIdIn(cutoff, gymIds, page, size);
        }
        if (raids.content().isEmpty()) {
            return new Page<>(List.of(), raids.page(), raids.size(),
                    raids.totalElements(), raids.totalPages());
        }
        List<RaidDetailView> content = toDetailViews(raids.content(), username, Map.of());
        return new Page<>(content, raids.page(), raids.size(),
                raids.totalElements(), raids.totalPages());
    }

    /**
     * Raids activas a distancia Haversine menor o igual a {@code radiusKm} km del
     * punto {@code (lat, lng)}, ordenadas por cercanía (empate: hora establecida
     * y luego id, para que la paginación sea determinista). El filtrado se
     * resuelve antes de paginar: ids de gimnasio dentro del radio vía
     * {@link GymDirectory}, raids activas de esos gimnasios, orden y página en
     * memoria —el conjunto activo dentro de un radio es acotado— de modo que los
     * metadatos reflejan únicamente el subconjunto filtrado. Si un gimnasio
     * dejara de resolverse como activo entre ambas lecturas (cambio de estado
     * concurrente), sus raids se descartan del resultado en lugar de fallar
     * (change fix-nearby-gym-status-race). Cada vista incluye {@code distanceKm}
     * con la distancia al punto redondeada a 1 decimal.
     */
    @Transactional(readOnly = true)
    public Page<RaidDetailView> listActiveNearby(String username, double lat, double lng,
                                                     int radiusKm, int page, int size) {
        OffsetDateTime cutoff = OffsetDateTime.now(clock).minus(RaidSchedule.ACTIVE_WINDOW);
        List<UUID> gymIds = gymDirectory.findIdsWithinRadius(lat, lng, radiusKm);
        if (gymIds.isEmpty()) {
            return new Page<>(List.of(), page, size, 0, 0);
        }
        List<Raid> raids = raidRepository.findAllByRaidTimeAfterAndGymIdIn(cutoff, gymIds);
        if (raids.isEmpty()) {
            return new Page<>(List.of(), page, size, 0, 0);
        }
        Map<UUID, GymView> gyms = gymDirectory.findAllByIds(
                raids.stream().map(Raid::getGymId).distinct().toList());
        // Un gimnasio que dejó de resolverse como activo a mitad de consulta
        // (cambio de estado concurrente) excluye sus raids del resultado en vez
        // de provocar un error: la distancia quedaría nula y el orden fallaría.
        List<Raid> resolvable = raids.stream()
                .filter(raid -> gyms.containsKey(raid.getGymId()))
                .toList();
        if (resolvable.isEmpty()) {
            return new Page<>(List.of(), page, size, 0, 0);
        }
        // Distancias precalculadas una sola vez: el ordenamiento las reutiliza.
        Map<UUID, Double> distanceKmByRaid = resolvable.stream().collect(Collectors.toMap(
                Raid::getId,
                raid -> distanceKm(gyms.get(raid.getGymId()), lat, lng)));
        List<Raid> sorted = resolvable.stream()
                .sorted(Comparator.comparingDouble(
                                (Raid raid) -> distanceKmByRaid.get(raid.getId()))
                        .thenComparing(Raid::getRaidTime)
                        .thenComparing(Raid::getId))
                .toList();
        long totalElements = sorted.size();
        int totalPages = (int) Math.ceil((double) totalElements / size);
        int from = Math.min(page * size, sorted.size());
        int to = Math.min(from + size, sorted.size());
        List<RaidDetailView> content = toDetailViews(sorted.subList(from, to), username, distanceKmByRaid);
        return new Page<>(content, page, size, totalElements, totalPages);
    }

    /**
     * Detalle de una raid por id para el endpoint público (change
     * add-public-raid-share-view): resuelve gimnasio, nivel y sprite del jefe y
     * el conteo de confirmados, con los indicadores de usuario actual en falso
     * ({@code confirmedByMe=false} y {@code canDelete=false}). Lanza
     * {@link RaidNotFoundException} (404) si la raid no existe o ya no está
     * activa.
     */
    @Transactional(readOnly = true)
    public RaidDetailView getPublicById(UUID id) {
        Raid raid = raidRepository.findById(id)
                .orElseThrow(() -> new RaidNotFoundException(id));
        if (!raid.isActive(OffsetDateTime.now(clock))) {
            throw new RaidNotFoundException(id);
        }
        return toDetailViews(List.of(raid), null, Map.of()).getFirst();
    }

    /** Distancia Haversine al punto del filtro; {@code null} si el gimnasio no se resolvió. */
    private static Double distanceKm(GymView gym, double lat, double lng) {
        if (gym == null) {
            return null;
        }
        return GeoDistance.roundToTenths(
                GeoDistance.kilometersBetween(lat, lng, gym.latitude(), gym.longitude()));
    }

    /**
     * Resuelve en lote los datos dependientes del contenido dado (confirmados,
     * gimnasios, niveles y sprites del jefe) y ensambla las vistas de detalle.
     * {@code distanceKmByRaid} aporta la distancia al punto del filtro de
     * cercanía; mapa vacío significa "sin filtro" y deja {@code distanceKm} nulo.
     */
    private List<RaidDetailView> toDetailViews(List<Raid> content, String username,
                                               Map<UUID, Double> distanceKmByRaid) {
        List<UUID> raidIds = content.stream().map(Raid::getId).toList();
        Map<UUID, Long> confirmedCounts = confirmationRepository.findByRaidIdIn(raidIds).stream()
                .collect(Collectors.groupingBy(RaidConfirmation::getRaidId, Collectors.counting()));
        // Sin usuario actual (lectura pública) no se consulta quién confirmó: el
        // indicador se queda en falso sin gastar la consulta.
        Set<UUID> confirmedByMe = username == null ? Set.of()
                : confirmationRepository.findByRaidIdInAndUsername(raidIds, username).stream()
                        .map(RaidConfirmation::getRaidId)
                        .collect(Collectors.toSet());
        Map<UUID, GymView> gyms = gymDirectory.findAllByIds(
                content.stream().map(Raid::getGymId).distinct().toList());
        Map<UUID, LevelView> levels = levelDirectory.findAllByIds(
                content.stream().map(Raid::getLevelId).distinct().toList());
        Map<Integer, PokemonView> pokemons = pokemonCatalog(content);

        return content.stream().map(raid -> new RaidDetailView(raid,
                gyms.get(raid.getGymId()),
                levels.get(raid.getLevelId()),
                pokemons.get(raid.getBossId()),
                raid.getBossTypes(),
                (int) (raid.getInitialConfirmed()
                        + confirmedCounts.getOrDefault(raid.getId(), 0L)),
                // username nulo indica la lectura pública (change
                // add-public-raid-share-view): sin usuario actual no hay
                // confirmación propia ni permiso de borrado.
                username != null && confirmedByMe.contains(raid.getId()),
                username != null && raid.canBeDeletedBy(username),
                distanceKmByRaid.get(raid.getId()))).toList();
    }

    /**
     * Catálogo Pokémon de la página resuelto en una sola pasada: antes se
     * recorría {@code findById} por cada {@code bossId} distinto sobre una lista
     * en memoria O(n).
     */
    private Map<Integer, PokemonView> pokemonCatalog(List<Raid> raids) {
        return pokemonDirectory.findAllByIds(
                raids.stream().map(Raid::getBossId).distinct().toList());
    }

}
