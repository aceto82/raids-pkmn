package com.raids.pkmn.pokemon.adapter.out.scheduling;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.DefaultResourceLoader;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import com.raids.pkmn.pokemon.adapter.out.catalog.PokemonDataLoader;
import com.raids.pkmn.pokemon.adapter.out.catalog.PokemonProperties;

import tools.jackson.databind.ObjectMapper;

/**
 * Test del job de refresco periódico (change periodic-pokemon-catalog-refresh): el
 * método programado delega en {@link PokemonDataLoader} (el catálogo queda refrescado
 * desde la PokeAPI) y no refresca con {@code refresh-enabled=false} (hermeticidad).
 */
class PokemonCatalogRefreshJobTest {

    private static final String BASE_URL = "http://pokeapi.test";
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private static PokemonProperties properties(boolean refreshEnabled) {
        return new PokemonProperties(
                new PokemonProperties.Api(BASE_URL, 2, Duration.ofSeconds(2), Duration.ofSeconds(5),
                        refreshEnabled, Duration.ofHours(6), 3, Duration.ofMillis(1)),
                new PokemonProperties.Data("classpath:test-pokemons.json", "classpath:pokemon-types.json"));
    }

    private static PokemonDataLoader newLoader(RestClient.Builder builder, PokemonProperties properties) {
        return new PokemonDataLoader(new DefaultResourceLoader(), OBJECT_MAPPER, properties,
                builder.baseUrl(BASE_URL).build());
    }

    @Test
    void scheduledRefreshDelegatesToLoader() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo(BASE_URL + "/pokemon?limit=2&offset=0"))
                .andRespond(withSuccess("""
                        {"next": null,
                         "results": [
                           {"name": "pikachu", "url": "https://pokeapi.co/api/v2/pokemon/25/"}
                         ]}
                        """, MediaType.APPLICATION_JSON));
        server.expect(requestTo(BASE_URL + "/type?limit=100&offset=0"))
                .andRespond(withSuccess("""
                        {"next": null,
                         "results": [
                           {"name": "electric", "url": "https://pokeapi.co/api/v2/type/electric/"}
                         ]}
                        """, MediaType.APPLICATION_JSON));
        server.expect(requestTo(BASE_URL + "/type/electric"))
                .andRespond(withSuccess("""
                        {"pokemon": [
                          {"pokemon": {"name": "pikachu", "url": "https://pokeapi.co/api/v2/pokemon/25/"}, "slot": 1}
                        ]}
                        """, MediaType.APPLICATION_JSON));

        PokemonProperties properties = properties(true);
        PokemonDataLoader loader = newLoader(builder, properties);
        loader.load();
        PokemonCatalogRefreshJob job = new PokemonCatalogRefreshJob(loader, properties);

        job.refreshCatalog();

        // El catálogo sirve los datos de la PokeAPI (pikachu), no el snapshot (bulbasaur).
        assertThat(loader.getPokemons()).hasSize(1);
        assertThat(loader.getPokemons().get(0).name()).isEqualTo("pikachu");
        // Los tipos también llegan reconstruidos desde /type en el mismo ciclo.
        assertThat(loader.getPokemons().get(0).types()).containsExactly("electric");
        server.verify();
    }

    @Test
    void doesNotRefreshWhenDisabled() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

        PokemonProperties properties = properties(false);
        PokemonDataLoader loader = newLoader(builder, properties);
        loader.load();
        PokemonCatalogRefreshJob job = new PokemonCatalogRefreshJob(loader, properties);

        job.refreshCatalog();

        // Snapshot intacto y cero llamadas HTTP: el flag desactiva el refresco periódico.
        assertThat(loader.getPokemons()).hasSize(1);
        assertThat(loader.getPokemons().get(0).name()).isEqualTo("bulbasaur");
        server.verify();
    }
}
