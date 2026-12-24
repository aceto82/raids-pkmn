package com.raids.pkmn.raid.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.raids.pkmn.raid.domain.exception.InvalidRaidException;

/**
 * Tests de los invariantes de {@link Raid} (change add-domain-invariants-raid-gym):
 * el constructor valida y normaliza antes de asignar, de modo que cualquier
 * caller —no solo el borde web— recibe un 400 en vez de persistir datos inválidos.
 */
class RaidTest {

    private static final UUID GYM_ID = UUID.randomUUID();
    private static final UUID LEVEL_ID = UUID.randomUUID();
    private static final OffsetDateTime RAID_TIME = OffsetDateTime.now().plusHours(1);
    private static final OffsetDateTime CREATED_AT = OffsetDateTime.now();

    private static Raid raid(List<String> bossTypes) {
        return new Raid(UUID.randomUUID(), GYM_ID, "ana", 150, "Mewtwo", bossTypes,
                false, true, LEVEL_ID, "yellow", false, 1, 2, RAID_TIME, CREATED_AT);
    }

    @Test
    void validRaidIsConstructedWithTrimmedValues() {
        Raid raid = raid(List.of("psychic", "fighting"));

        assertThat(raid.getBossId()).isEqualTo(150);
        assertThat(raid.getBossName()).isEqualTo("Mewtwo");
        assertThat(raid.getCreatedBy()).isEqualTo("ana");
        assertThat(raid.getGymColor()).isEqualTo("yellow");
        assertThat(raid.getRound()).isEqualTo(1);
        assertThat(raid.getInitialConfirmed()).isEqualTo(2);
        assertThat(raid.isActive(RAID_TIME)).isTrue();
        assertThat(raid.isExpired(RAID_TIME.plusHours(25))).isTrue();
    }

    @Test
    void nullIdOrInstantRejectsTheRaid() {
        assertThatThrownBy(() -> new Raid(null, GYM_ID, "ana", 150, "Mewtwo", List.of("psychic"),
                false, false, LEVEL_ID, "yellow", false, 1, 2, RAID_TIME, CREATED_AT))
                .isInstanceOf(InvalidRaidException.class)
                .hasMessageContaining("identificador");
        assertThatThrownBy(() -> new Raid(UUID.randomUUID(), null, "ana", 150, "Mewtwo", List.of("psychic"),
                false, false, LEVEL_ID, "yellow", false, 1, 2, RAID_TIME, CREATED_AT))
                .isInstanceOf(InvalidRaidException.class)
                .hasMessageContaining("gimnasio");
        assertThatThrownBy(() -> new Raid(UUID.randomUUID(), GYM_ID, "ana", 150, "Mewtwo", List.of("psychic"),
                false, false, null, "yellow", false, 1, 2, RAID_TIME, CREATED_AT))
                .isInstanceOf(InvalidRaidException.class)
                .hasMessageContaining("nivel");
        assertThatThrownBy(() -> new Raid(UUID.randomUUID(), GYM_ID, "ana", 150, "Mewtwo", List.of("psychic"),
                false, false, LEVEL_ID, "yellow", false, 1, 2, null, CREATED_AT))
                .isInstanceOf(InvalidRaidException.class)
                .hasMessageContaining("hora");
        assertThatThrownBy(() -> new Raid(UUID.randomUUID(), GYM_ID, "ana", 150, "Mewtwo", List.of("psychic"),
                false, false, LEVEL_ID, "yellow", false, 1, 2, RAID_TIME, null))
                .isInstanceOf(InvalidRaidException.class)
                .hasMessageContaining("creación");
    }

    @Test
    void nonPositiveBossIdIsRejected() {
        assertThatThrownBy(() -> raidWithBossId(0))
                .isInstanceOf(InvalidRaidException.class)
                .hasMessageContaining("positivo");
        assertThatThrownBy(() -> raidWithBossId(-150))
                .isInstanceOf(InvalidRaidException.class)
                .hasMessageContaining("positivo");
    }

    @Test
    void blankOrTooLongBossNameIsRejected() {
        assertThatThrownBy(() -> raidWithBossName(null))
                .isInstanceOf(InvalidRaidException.class)
                .hasMessageContaining("nombre del jefe");
        assertThatThrownBy(() -> raidWithBossName("   "))
                .isInstanceOf(InvalidRaidException.class)
                .hasMessageContaining("nombre del jefe");
        assertThatThrownBy(() -> raidWithBossName("x".repeat(256)))
                .isInstanceOf(InvalidRaidException.class)
                .hasMessageContaining("255");
    }

    @Test
    void blankOrTooLongCreatorIsRejected() {
        assertThatThrownBy(() -> new Raid(UUID.randomUUID(), GYM_ID, "  ", 150, "Mewtwo", List.of("psychic"),
                false, false, LEVEL_ID, "yellow", false, 1, 2, RAID_TIME, CREATED_AT))
                .isInstanceOf(InvalidRaidException.class)
                .hasMessageContaining("usuario");
        assertThatThrownBy(() -> new Raid(UUID.randomUUID(), GYM_ID, "u".repeat(256), 150, "Mewtwo", List.of("psychic"),
                false, false, LEVEL_ID, "yellow", false, 1, 2, RAID_TIME, CREATED_AT))
                .isInstanceOf(InvalidRaidException.class)
                .hasMessageContaining("255");
    }

    @Test
    void gymColorOutsideTheGamePaletteIsRejected() {
        assertThatThrownBy(() -> raidWithGymColor("purple"))
                .isInstanceOf(InvalidRaidException.class)
                .hasMessageContaining("color del gimnasio");
        assertThatThrownBy(() -> raidWithGymColor(null))
                .isInstanceOf(InvalidRaidException.class)
                .hasMessageContaining("color del gimnasio");
    }

    @Test
    void roundAndInitialConfirmedOutsideTheirRangeAreRejected() {
        assertThatThrownBy(() -> raidWithRound(0))
                .isInstanceOf(InvalidRaidException.class)
                .hasMessageContaining("ronda");
        assertThatThrownBy(() -> raidWithRound(7))
                .isInstanceOf(InvalidRaidException.class)
                .hasMessageContaining("ronda");
        assertThatThrownBy(() -> raidWithInitialConfirmed(0))
                .isInstanceOf(InvalidRaidException.class)
                .hasMessageContaining("confirmados");
        assertThatThrownBy(() -> raidWithInitialConfirmed(21))
                .isInstanceOf(InvalidRaidException.class)
                .hasMessageContaining("confirmados");
    }

    @Test
    void bossTypesAreTrimmedAndDeduplicatedPreservingOrder() {
        Raid raid = raid(List.of(" fire ", "fire", "flying"));

        assertThat(raid.getBossTypes()).containsExactly("fire", "flying");
    }

    @Test
    void nullBossTypesPersistAnEmptyCsv() {
        Raid raid = raid(null);

        assertThat(raid.getBossTypes()).isEmpty();
    }

    @Test
    void bossTypesParseCsvDiscardingBlankElements() {
        Raid raid = raid(List.of("fire", "flying"));

        assertThat(raid.getBossTypes()).containsExactly("fire", "flying");
    }

    @Test
    void blankOrNullBossTypeIsRejected() {
        assertThatThrownBy(() -> raid(List.of(" ")))
                .isInstanceOf(InvalidRaidException.class)
                .hasMessageContaining("blanco");
        assertThatThrownBy(() -> raid(java.util.Arrays.asList("fire", null)))
                .isInstanceOf(InvalidRaidException.class)
                .hasMessageContaining("blanco");
    }

    @Test
    void bossTypeContainingCommaIsRejected() {
        assertThatThrownBy(() -> raid(List.of("fire,flying")))
                .isInstanceOf(InvalidRaidException.class)
                .hasMessageContaining("comas");
    }

    @Test
    void moreThanTwoBossTypesAreRejected() {
        assertThatThrownBy(() -> raid(List.of("fire", "water", "grass")))
                .isInstanceOf(InvalidRaidException.class)
                .hasMessageContaining("2 tipos");
    }

    @Test
    void bossTypesCsvOverOneHundredCharactersIsRejected() {
        String longType = "a".repeat(60);
        assertThatThrownBy(() -> raid(List.of(longType, "b".repeat(41))))
                .isInstanceOf(InvalidRaidException.class)
                .hasMessageContaining("100 caracteres");
        assertThatCode(() -> raid(List.of("a".repeat(50), "b".repeat(49)))).doesNotThrowAnyException();
    }

    private static Raid raidWithBossId(int bossId) {
        return new Raid(UUID.randomUUID(), GYM_ID, "ana", bossId, "Mewtwo", List.of("psychic"),
                false, false, LEVEL_ID, "yellow", false, 1, 2, RAID_TIME, CREATED_AT);
    }

    private static Raid raidWithBossName(String bossName) {
        return new Raid(UUID.randomUUID(), GYM_ID, "ana", 150, bossName, List.of("psychic"),
                false, false, LEVEL_ID, "yellow", false, 1, 2, RAID_TIME, CREATED_AT);
    }

    private static Raid raidWithGymColor(String gymColor) {
        return new Raid(UUID.randomUUID(), GYM_ID, "ana", 150, "Mewtwo", List.of("psychic"),
                false, false, LEVEL_ID, gymColor, false, 1, 2, RAID_TIME, CREATED_AT);
    }

    private static Raid raidWithRound(int round) {
        return new Raid(UUID.randomUUID(), GYM_ID, "ana", 150, "Mewtwo", List.of("psychic"),
                false, false, LEVEL_ID, "yellow", false, round, 2, RAID_TIME, CREATED_AT);
    }

    private static Raid raidWithInitialConfirmed(int initialConfirmed) {
        return new Raid(UUID.randomUUID(), GYM_ID, "ana", 150, "Mewtwo", List.of("psychic"),
                false, false, LEVEL_ID, "yellow", false, 1, initialConfirmed, RAID_TIME, CREATED_AT);
    }
}
