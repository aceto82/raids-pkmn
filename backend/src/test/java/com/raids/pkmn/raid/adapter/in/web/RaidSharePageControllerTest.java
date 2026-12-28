package com.raids.pkmn.raid.adapter.in.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.raids.pkmn.gym.adapter.out.persistence.GymJpaRepository;
import com.raids.pkmn.level.adapter.out.persistence.LevelJpaRepository;
import com.raids.pkmn.raid.domain.Raid;
import com.raids.pkmn.raid.adapter.out.persistence.RaidJpaRepository;
import com.raids.pkmn.support.DatabaseCleanerExtension;
import com.raids.pkmn.support.SharedPostgres;

/**
 * Tests de la página de compartir con OpenGraph (change
 * add-public-raid-share-view, tasks 2.1 y 2.2): los crawlers leen los metadatos
 * del HTML sin sesión y la página redirige a la vista pública de la SPA.
 */
@SpringBootTest(properties = {"pokemon.api.base-url=http://127.0.0.1:1", "pokemon.api.refresh-enabled=false"})
@AutoConfigureMockMvc
@Transactional
@ExtendWith(DatabaseCleanerExtension.class)
class RaidSharePageControllerTest {

    @DynamicPropertySource
    static void datasourceProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", SharedPostgres.INSTANCE::getJdbcUrl);
        registry.add("spring.datasource.username", SharedPostgres.INSTANCE::getUsername);
        registry.add("spring.datasource.password", SharedPostgres.INSTANCE::getPassword);
    }

    private static final String FRONTEND_ORIGIN = "http://localhost:4200";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RaidJpaRepository raidRepository;

    @Autowired
    private GymJpaRepository gymRepository;

    @Autowired
    private LevelJpaRepository levelRepository;

    private Raid saveRaid(int bossId, boolean bossShiny, OffsetDateTime raidTime) {
        UUID gymId = gymRepository.findAll().get(0).getId();
        UUID levelId = levelRepository.findByStatusOrderByOrderAsc("A").get(0).getId();
        return raidRepository.save(new Raid(UUID.randomUUID(), gymId, "owner", bossId, "Mewtwo",
                List.of("psychic", "fighting"), bossShiny, true, levelId, "yellow", false, 1, 2,
                raidTime, OffsetDateTime.now()));
    }

    private String htmlOf(Raid raid) throws Exception {
        return mockMvc.perform(get("/r/{id}", raid.getId()))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/html"))
                .andReturn().getResponse().getContentAsString();
    }

    @Test
    void shinyRaidServesShinySpriteAndRedirectsToThePublicView() throws Exception {
        Raid raid = saveRaid(150, true, OffsetDateTime.now().plusMinutes(10));

        String html = htmlOf(raid);

        assertThat(html).contains("property=\"og:image\"")
                .contains("/shiny/150.png");
        assertThat(html).contains("property=\"og:title\"")
                .contains("Mewtwo");
        assertThat(html).contains("property=\"og:url\"").contains(FRONTEND_ORIGIN);
        assertThat(html).contains("http-equiv=\"refresh\"")
                .contains(FRONTEND_ORIGIN + "/raids/" + raid.getId());
    }

    @Test
    void nonShinyRaidServesTheNormalSprite() throws Exception {
        Raid raid = saveRaid(150, false, OffsetDateTime.now().plusMinutes(10));

        String html = htmlOf(raid);

        assertThat(html).contains("official-artwork/150.png")
                .doesNotContain("/shiny/150.png");
    }

    /** Un jefe sin sprite en el catálogo omite og:image en vez de inventar una imagen. */
    @Test
    void raidWithoutSpriteOmitsTheImageMeta() throws Exception {
        Raid raid = saveRaid(999999, false, OffsetDateTime.now().plusMinutes(10));

        String html = htmlOf(raid);

        assertThat(html).doesNotContain("og:image");
        assertThat(html).contains("property=\"og:title\"");
    }

    @Test
    void inactiveOrMissingRaidReturnsNotFound() throws Exception {
        Raid expired = saveRaid(150, false, OffsetDateTime.now().minusMinutes(40));

        mockMvc.perform(get("/r/{id}", expired.getId()))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/r/{id}", UUID.randomUUID()))
                .andExpect(status().isNotFound());
    }
}
