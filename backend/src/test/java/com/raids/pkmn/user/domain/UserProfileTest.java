package com.raids.pkmn.user.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.OffsetDateTime;

import org.junit.jupiter.api.Test;

import com.raids.pkmn.user.domain.exception.InvalidUserProfileException;

/**
 * Tests unitarios del agregado {@link UserProfile} (change add-user-profile):
 * las invariantes de la ciudad de preferencia y el equipo se validan en el
 * dominio, no en los servicios.
 */
class UserProfileTest {

    private static final String SUBJECT = "a1b2c3d4-e5f6-7890-abcd-ef1234567890";
    private static final OffsetDateTime NOW = OffsetDateTime.parse("2026-12-27T10:00:00-05:00");

    @Test
    void perfilVacioSeCreaSinCiudadNiEquipo() {
        UserProfile profile = new UserProfile(SUBJECT, null, null, NOW);

        assertThat(profile.getKeycloakSubject()).isEqualTo(SUBJECT);
        assertThat(profile.getPreferredCity()).isNull();
        assertThat(profile.getTeam()).isNull();
        assertThat(profile.getUpdatedAt()).isEqualTo(NOW);
    }

    @Test
    void perfilConCiudadYEquipoSeNormaliza() {
        UserProfile profile = new UserProfile(SUBJECT, " Bucaramanga ", Team.RED, NOW);

        assertThat(profile.getPreferredCity()).isEqualTo("Bucaramanga");
        assertThat(profile.getTeam()).isEqualTo(Team.RED);
    }

    @Test
    void ciudadEnBlancoSeRechaza() {
        assertThatThrownBy(() -> new UserProfile(SUBJECT, "   ", null, NOW))
                .isInstanceOf(InvalidUserProfileException.class)
                .hasMessageContaining("blanco");
    }

    @Test
    void ciudadDemasiadoLargaSeRechaza() {
        assertThatThrownBy(() -> new UserProfile(SUBJECT, "c".repeat(101), null, NOW))
                .isInstanceOf(InvalidUserProfileException.class)
                .hasMessageContaining("100");
    }

    @Test
    void identificadorDeCuentaAusenteSeRechaza() {
        assertThatThrownBy(() -> new UserProfile(" ", null, null, NOW))
                .isInstanceOf(InvalidUserProfileException.class)
                .hasMessageContaining("Keycloak");
    }

    @Test
    void updateReemplazaAmbosCamposYLimpiaLosNulos() {
        UserProfile profile = new UserProfile(SUBJECT, "Bucaramanga", Team.BLUE, NOW);

        profile.update(null, Team.YELLOW, NOW.plusHours(1));

        assertThat(profile.getPreferredCity()).isNull();
        assertThat(profile.getTeam()).isEqualTo(Team.YELLOW);
        assertThat(profile.getUpdatedAt()).isEqualTo(NOW.plusHours(1));
    }

    @Test
    void updateRechazaCiudadInvalidaSinMutarElPerfil() {
        UserProfile profile = new UserProfile(SUBJECT, "Bucaramanga", Team.RED, NOW);

        assertThatThrownBy(() -> profile.update("c".repeat(101), Team.BLUE, NOW))
                .isInstanceOf(InvalidUserProfileException.class);

        // La ciudad y el equipo quedan intactos tras el rechazo.
        assertThat(profile.getPreferredCity()).isEqualTo("Bucaramanga");
        assertThat(profile.getTeam()).isEqualTo(Team.RED);
    }

    @Test
    void teamResuelveValoresJsonSinDistinguirMayusculas() {
        assertThat(Team.fromValue("red")).contains(Team.RED);
        assertThat(Team.fromValue("YELLOW")).contains(Team.YELLOW);
        assertThat(Team.fromValue("Blue")).contains(Team.BLUE);
        assertThat(Team.fromValue("white")).isEmpty();
        assertThat(Team.fromValue("")).isEmpty();
        assertThat(Team.fromValue(null)).isEmpty();
        assertThat(Team.RED.getValue()).isEqualTo("red");
    }
}
