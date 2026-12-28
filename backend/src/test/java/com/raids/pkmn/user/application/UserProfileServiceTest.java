package com.raids.pkmn.user.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.raids.pkmn.user.application.port.out.UserProfileRepository;
import com.raids.pkmn.user.domain.Team;
import com.raids.pkmn.user.domain.UserProfile;
import com.raids.pkmn.user.domain.exception.InvalidUserProfileException;

/**
 * Tests unitarios de {@link UserProfileService} (change add-user-profile)
 * sobre un puerto de salida falso en memoria: la lectura no persiste, la
 * escritura hace upsert perezoso y los {@code sub} de Keycloak aíslan
 * perfiles.
 */
class UserProfileServiceTest {

    private static final String SUBJECT_A = "subject-a";
    private static final String SUBJECT_B = "subject-b";
    private static final OffsetDateTime FIXED_NOW =
            OffsetDateTime.parse("2026-12-27T10:00:00-05:00");

    private FakeUserProfileRepository repository;
    private UserProfileService service;

    @BeforeEach
    void setUp() {
        repository = new FakeUserProfileRepository();
        Clock clock = Clock.fixed(Instant.parse("2026-12-27T15:00:00Z"), ZoneId.of("UTC"));
        service = new UserProfileService(repository, clock);
    }

    @Test
    void getProfileSinRegistroDevuelveVistaVaciaYSinPersistir() {
        UserProfileView view = service.getProfile(SUBJECT_A);

        assertThat(view.preferredCity()).isNull();
        assertThat(view.team()).isNull();
        assertThat(repository.saved).isEmpty();
    }

    @Test
    void getProfileConRegistroDevuelveSusValores() {
        repository.saved.put(SUBJECT_A, new UserProfile(SUBJECT_A, "Bucaramanga", Team.RED, FIXED_NOW));

        UserProfileView view = service.getProfile(SUBJECT_A);

        assertThat(view.preferredCity()).isEqualTo("Bucaramanga");
        assertThat(view.team()).isEqualTo(Team.RED);
    }

    @Test
    void primerPatchCreaElPerfil() {
        UserProfileView view = service.updateProfile(SUBJECT_A,
                new UpdateUserProfileCommand("Medellín", Team.BLUE));

        assertThat(view.preferredCity()).isEqualTo("Medellín");
        assertThat(view.team()).isEqualTo(Team.BLUE);
        UserProfile persisted = repository.saved.get(SUBJECT_A);
        assertThat(persisted).isNotNull();
        assertThat(persisted.getUpdatedAt()).isEqualTo(FIXED_NOW);
    }

    @Test
    void segundoPatchActualizaSinDuplicar() {
        service.updateProfile(SUBJECT_A, new UpdateUserProfileCommand("Medellín", Team.BLUE));
        UserProfileView view = service.updateProfile(SUBJECT_A,
                new UpdateUserProfileCommand("Cali", Team.YELLOW));

        assertThat(view.preferredCity()).isEqualTo("Cali");
        assertThat(view.team()).isEqualTo(Team.YELLOW);
        assertThat(repository.saved).containsOnlyKeys(SUBJECT_A);
        assertThat(repository.saveCount).isEqualTo(2);
    }

    @Test
    void patchConCamposNulosLosDejaSinDefinir() {
        service.updateProfile(SUBJECT_A, new UpdateUserProfileCommand("Medellín", Team.BLUE));

        UserProfileView view = service.updateProfile(SUBJECT_A, new UpdateUserProfileCommand(null, null));

        assertThat(view.preferredCity()).isNull();
        assertThat(view.team()).isNull();
    }

    @Test
    void subjectsDistintosAislanPerfiles() {
        service.updateProfile(SUBJECT_A, new UpdateUserProfileCommand("Medellín", Team.BLUE));
        service.updateProfile(SUBJECT_B, new UpdateUserProfileCommand("Cali", Team.RED));

        assertThat(service.getProfile(SUBJECT_A).preferredCity()).isEqualTo("Medellín");
        assertThat(service.getProfile(SUBJECT_B).preferredCity()).isEqualTo("Cali");
        assertThat(service.getProfile("otro-subject").preferredCity()).isNull();
    }

    @Test
    void patchConCiudadInvalidaFallaSinPersistir() {
        assertThatThrownBy(() -> service.updateProfile(SUBJECT_A,
                new UpdateUserProfileCommand("   ", Team.BLUE)))
                .isInstanceOf(InvalidUserProfileException.class);

        assertThat(repository.saved).isEmpty();
    }

    /** Puerto de salida falso en memoria: guarda por {@code sub} y cuenta escrituras. */
    private static final class FakeUserProfileRepository implements UserProfileRepository {

        private final Map<String, UserProfile> saved = new HashMap<>();
        private int saveCount;

        @Override
        public Optional<UserProfile> findByKeycloakSubject(String keycloakSubject) {
            return Optional.ofNullable(saved.get(keycloakSubject));
        }

        @Override
        public UserProfile save(UserProfile profile) {
            saveCount++;
            saved.put(profile.getKeycloakSubject(), profile);
            return profile;
        }
    }
}
