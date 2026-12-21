package com.raids.pkmn.raid.application;

import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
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
import com.raids.pkmn.raid.application.port.out.RaidPage;
import com.raids.pkmn.raid.application.port.out.RaidRepository;
import com.raids.pkmn.raid.domain.Raid;
import com.raids.pkmn.raid.domain.RaidConfirmation;
import com.raids.pkmn.raid.domain.RaidSchedule;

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

    public RaidReadService(RaidRepository raidRepository,
                           RaidConfirmationRepository confirmationRepository,
                           GymDirectory gymDirectory,
                           LevelDirectory levelDirectory,
                           PokemonDirectory pokemonDirectory) {
        this.raidRepository = raidRepository;
        this.confirmationRepository = confirmationRepository;
        this.gymDirectory = gymDirectory;
        this.levelDirectory = levelDirectory;
        this.pokemonDirectory = pokemonDirectory;
    }

    /**
     * Raids activas (hora establecida + 20 minutos posterior a {@code now})
     * paginadas en servidor, con los datos de gimnasio, nivel y sprite del jefe
     * resueltos en lote solo sobre el contenido de la página y el conteo de
     * confirmados marcado para el usuario actual.
     */
    @Transactional(readOnly = true)
    public RaidPage<RaidDetailView> listActive(String username, int page, int size) {
        return listActive(username, null, page, size);
    }

    /**
     * Como {@link #listActive(String, int, int)}, restringido opcionalmente a las
     * raids cuyo gimnasio pertenece a {@code city}. El filtrado se resuelve antes
     * de paginar (ids de gimnasio de la ciudad vía {@link GymDirectory}), de modo
     * que los metadatos reflejen únicamente el subconjunto filtrado.
     */
    @Transactional(readOnly = true)
    public RaidPage<RaidDetailView> listActive(String username, String city, int page, int size) {
        OffsetDateTime now = OffsetDateTime.now();
        OffsetDateTime cutoff = now.minus(RaidSchedule.ACTIVE_WINDOW);
        RaidPage<Raid> raids;
        if (city == null || city.isBlank()) {
            raids = raidRepository.findByRaidTimeAfter(cutoff, page, size);
        } else {
            List<UUID> gymIds = gymDirectory.findIdsByCity(city);
            if (gymIds.isEmpty()) {
                return new RaidPage<>(List.of(), page, size, 0, 0);
            }
            raids = raidRepository.findByRaidTimeAfterAndGymIdIn(cutoff, gymIds, page, size);
        }
        if (raids.content().isEmpty()) {
            return new RaidPage<>(List.of(), raids.page(), raids.size(),
                    raids.totalElements(), raids.totalPages());
        }
        List<Raid> content = raids.content();
        List<UUID> raidIds = content.stream().map(Raid::getId).toList();
        Map<UUID, Long> confirmedCounts = confirmationRepository.findByRaidIdIn(raidIds).stream()
                .collect(Collectors.groupingBy(RaidConfirmation::getRaidId, Collectors.counting()));
        Set<UUID> confirmedByMe = confirmationRepository.findByRaidIdInAndUsername(raidIds, username).stream()
                .map(RaidConfirmation::getRaidId)
                .collect(Collectors.toSet());
        Map<UUID, GymView> gyms = gymDirectory.findAllByIds(
                content.stream().map(Raid::getGymId).distinct().toList());
        Map<UUID, LevelView> levels = levelDirectory.findAllByIds(
                content.stream().map(Raid::getLevelId).distinct().toList());
        Map<Integer, PokemonView> pokemons = pokemonCatalog(content);

        return new RaidPage<>(content.stream().map(raid -> new RaidDetailView(raid,
                gyms.get(raid.getGymId()),
                levels.get(raid.getLevelId()),
                pokemons.get(raid.getBossId()),
                splitTypes(raid.getBossTypes()),
                (int) (raid.getInitialConfirmed()
                        + confirmedCounts.getOrDefault(raid.getId(), 0L)),
                confirmedByMe.contains(raid.getId()),
                raid.canBeDeletedBy(username))).toList(),
                raids.page(), raids.size(), raids.totalElements(), raids.totalPages());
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

    private List<String> splitTypes(String bossTypes) {
        if (bossTypes == null || bossTypes.isBlank()) {
            return List.of();
        }
        return Arrays.stream(bossTypes.split(","))
                .map(String::trim)
                .filter(type -> !type.isEmpty())
                .toList();
    }
}
