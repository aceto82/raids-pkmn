package com.raids.pkmn.raid.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.raids.pkmn.raid.domain.exception.InvalidRaidScheduleException;

/** Tests unitarios de la política de ventanas {@link RaidSchedule} y de los métodos de {@link Raid}. */
class RaidScheduleTest {

    @Test
    void isActiveCoversTheTwentyMinuteWindowAfterTheScheduledTime() {
        OffsetDateTime raidTime = OffsetDateTime.now().plusHours(1);
        assertThat(RaidSchedule.isActive(raidTime, raidTime.plusMinutes(20).minusSeconds(1))).isTrue();
        assertThat(RaidSchedule.isActive(raidTime, raidTime.plusMinutes(20))).isFalse();
        assertThat(RaidSchedule.isActive(raidTime, raidTime.minusMinutes(1))).isTrue();
    }

    @Test
    void validatePublicationRejectsNullPastAndMoreThanThreeHoursAhead() {
        OffsetDateTime now = OffsetDateTime.now();
        assertThatThrownBy(() -> RaidSchedule.validatePublication(null, now))
                .isInstanceOf(InvalidRaidScheduleException.class);
        assertThatThrownBy(() -> RaidSchedule.validatePublication(now.minusSeconds(1), now))
                .isInstanceOf(InvalidRaidScheduleException.class)
                .hasMessageContaining("anterior");
        assertThatThrownBy(() -> RaidSchedule.validatePublication(now.plusHours(3).plusSeconds(1), now))
                .isInstanceOf(InvalidRaidScheduleException.class)
                .hasMessageContaining("3 horas");
    }

    @Test
    void validatePublicationAcceptsNowAndExactlyThreeHoursAhead() {
        OffsetDateTime now = OffsetDateTime.now();
        assertThatCode(() -> RaidSchedule.validatePublication(now, now)).doesNotThrowAnyException();
        assertThatCode(() -> RaidSchedule.validatePublication(now.plusHours(3), now)).doesNotThrowAnyException();
    }

    @Test
    void raidDelegatesActivityAndExpiryToTheSchedule() {
        OffsetDateTime raidTime = OffsetDateTime.now().plusHours(1);
        Raid raid = new Raid(UUID.randomUUID(), UUID.randomUUID(), "ana", 150, "Mewtwo",
                List.of("psychic"), false, true, UUID.randomUUID(), "yellow", false, 1, 2, raidTime, raidTime);
        assertThat(raid.isActive(raidTime.plusMinutes(19))).isTrue();
        assertThat(raid.isActive(raidTime.plusMinutes(21))).isFalse();
        assertThat(raid.isExpired(raidTime.plusHours(24).minusSeconds(1))).isFalse();
        assertThat(raid.isExpired(raidTime.plusHours(24).plusSeconds(1))).isTrue();
    }

    @Test
    void canBeDeletedByOnlyTheCreator() {
        Raid raid = new Raid(UUID.randomUUID(), UUID.randomUUID(), "ana", 150, "Mewtwo",
                List.of("psychic"), false, true, UUID.randomUUID(), "yellow", false, 1, 2,
                OffsetDateTime.now().plusHours(1), OffsetDateTime.now());
        assertThat(raid.canBeDeletedBy("ana")).isTrue();
        assertThat(raid.canBeDeletedBy("luis")).isFalse();
        assertThat(raid.canBeDeletedBy(null)).isFalse();
    }
}
