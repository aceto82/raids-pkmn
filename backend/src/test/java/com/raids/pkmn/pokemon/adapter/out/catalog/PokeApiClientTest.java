package com.raids.pkmn.pokemon.adapter.out.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import com.raids.pkmn.pokemon.domain.Pokemon;

/**
 * Test unitario de {@link PokeApiClient} (change extract-pokeapi-client): el ciclo
 * completo obtiene el listado paginado de {@code /pokemon} y la inversión de
 * {@code /type}, deriva los sprites desde el id y mapea al dominio; ante fallos
 * transitorios reintenta el ciclo completo y, al agotarse los intentos, relanza la
 * excepción sin devolver un catálogo parcial.
 */
class PokeApiClientTest {

    private static final String BASE_URL = "http://pokeapi.test";
    private static final String SPRITES_BASE =
            "https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/other/official-artwork/";

    private PokeApiClient newClient(RestClient.Builder builder) {
        return newClient(builder, 3);
    }

    private PokeApiClient newClient(RestClient.Builder builder, int maxAttempts) {
        return new PokeApiClient(new PokemonProperties(
                        new PokemonProperties.Api(BASE_URL, 2, Duration.ofSeconds(2), Duration.ofSeconds(5),
                                true, Duration.ofHours(6), maxAttempts, Duration.ofMillis(1)),
                        new PokemonProperties.Data("classpath:test-pokemons.json")),
                builder.baseUrl(BASE_URL).build());
    }

    @Test
    void fetchCatalogPaginatesPokemonsAndMapsTypesAndSprites() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

        server.expect(requestTo(BASE_URL + "/pokemon?limit=2&offset=0"))
                .andRespond(withSuccess("""
                        {"next": "http://pokeapi.test/pokemon?limit=2&offset=2",
                         "results": [
                           {"name": "bulbasaur", "url": "https://pokeapi.co/api/v2/pokemon/1/"},
                           {"name": "ivysaur", "url": "https://pokeapi.co/api/v2/pokemon/2/"}
                         ]}
                        """, MediaType.APPLICATION_JSON));
        server.expect(requestTo(BASE_URL + "/pokemon?limit=2&offset=2"))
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
                           {"name": "grass", "url": "https://pokeapi.co/api/v2/type/grass/"},
                           {"name": "poison", "url": "https://pokeapi.co/api/v2/type/poison/"}
                         ]}
                        """, MediaType.APPLICATION_JSON));
        server.expect(requestTo(BASE_URL + "/type/grass"))
                .andRespond(withSuccess("""
                        {"pokemon": [
                          {"pokemon": {"name": "bulbasaur", "url": "https://pokeapi.co/api/v2/pokemon/1/"}, "slot": 1},
                          {"pokemon": {"name": "ivysaur", "url": "https://pokeapi.co/api/v2/pokemon/2/"}, "slot": 1}
                        ]}
                        """, MediaType.APPLICATION_JSON));
        server.expect(requestTo(BASE_URL + "/type/poison"))
                .andRespond(withSuccess("""
                        {"pokemon": [
                          {"pokemon": {"name": "bulbasaur", "url": "https://pokeapi.co/api/v2/pokemon/1/"}, "slot": 2},
                          {"pokemon": {"name": "ivysaur", "url": "https://pokeapi.co/api/v2/pokemon/2/"}, "slot": 2}
                        ]}
                        """, MediaType.APPLICATION_JSON));

        List<Pokemon> pokemons = newClient(builder).fetchCatalog();

        assertThat(pokemons).hasSize(3);
        assertThat(pokemons.get(0)).satisfies(pokemon -> {
            assertThat(pokemon.id()).isEqualTo(1L);
            assertThat(pokemon.name()).isEqualTo("bulbasaur");
            assertThat(pokemon.spriteUrl()).isEqualTo(SPRITES_BASE + "1.png");
            assertThat(pokemon.sprites().frontDefault()).isEqualTo(SPRITES_BASE + "1.png");
            assertThat(pokemon.sprites().frontShiny()).isEqualTo(SPRITES_BASE + "shiny/1.png");
            assertThat(pokemon.types()).containsExactly("grass", "poison");
        });
        assertThat(pokemons.get(2).id()).isEqualTo(25L);
        server.verify();
    }

    @Test
    void fetchCatalogOrdersTypesBySlotNotByQueryOrder() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

        server.expect(requestTo(BASE_URL + "/pokemon?limit=2&offset=0"))
                .andRespond(withSuccess("""
                        {"next": null,
                         "results": [
                           {"name": "bulbasaur", "url": "https://pokeapi.co/api/v2/pokemon/1/"}
                         ]}
                        """, MediaType.APPLICATION_JSON));
        server.expect(requestTo(BASE_URL + "/type?limit=100&offset=0"))
                .andRespond(withSuccess("""
                        {"next": null,
                         "results": [
                           {"name": "poison", "url": "https://pokeapi.co/api/v2/type/poison/"},
                           {"name": "grass", "url": "https://pokeapi.co/api/v2/type/grass/"}
                         ]}
                        """, MediaType.APPLICATION_JSON));
        // poison se consulta primero, pero bulbasaur lo ocupa en el slot 2: el orden
        // final de los tipos lo decide el slot, no el orden de consulta.
        server.expect(requestTo(BASE_URL + "/type/poison"))
                .andRespond(withSuccess("""
                        {"pokemon": [
                          {"pokemon": {"name": "bulbasaur", "url": "https://pokeapi.co/api/v2/pokemon/1/"}, "slot": 2}
                        ]}
                        """, MediaType.APPLICATION_JSON));
        server.expect(requestTo(BASE_URL + "/type/grass"))
                .andRespond(withSuccess("""
                        {"pokemon": [
                          {"pokemon": {"name": "bulbasaur", "url": "https://pokeapi.co/api/v2/pokemon/1/"}, "slot": 1}
                        ]}
                        """, MediaType.APPLICATION_JSON));

        List<Pokemon> pokemons = newClient(builder).fetchCatalog();

        assertThat(pokemons).singleElement()
                .satisfies(pokemon -> assertThat(pokemon.types()).containsExactly("grass", "poison"));
        server.verify();
    }

    @Test
    void fetchCatalogGivesNewIdsTheirTypesFromPokeApi() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

        server.expect(requestTo(BASE_URL + "/pokemon?limit=2&offset=0"))
                .andRespond(withSuccess("""
                        {"next": null,
                         "results": [
                           {"name": "bulbasaur", "url": "https://pokeapi.co/api/v2/pokemon/1/"},
                           {"name": "deoxys-attack", "url": "https://pokeapi.co/api/v2/pokemon/10001/"}
                         ]}
                        """, MediaType.APPLICATION_JSON));
        server.expect(requestTo(BASE_URL + "/type?limit=100&offset=0"))
                .andRespond(withSuccess("""
                        {"next": null,
                         "results": [
                           {"name": "grass", "url": "https://pokeapi.co/api/v2/type/grass/"},
                           {"name": "poison", "url": "https://pokeapi.co/api/v2/type/poison/"},
                           {"name": "psychic", "url": "https://pokeapi.co/api/v2/type/psychic/"}
                         ]}
                        """, MediaType.APPLICATION_JSON));
        server.expect(requestTo(BASE_URL + "/type/grass"))
                .andRespond(withSuccess("""
                        {"pokemon": [
                          {"pokemon": {"name": "bulbasaur", "url": "https://pokeapi.co/api/v2/pokemon/1/"}, "slot": 1}
                        ]}
                        """, MediaType.APPLICATION_JSON));
        server.expect(requestTo(BASE_URL + "/type/poison"))
                .andRespond(withSuccess("""
                        {"pokemon": [
                          {"pokemon": {"name": "bulbasaur", "url": "https://pokeapi.co/api/v2/pokemon/1/"}, "slot": 2}
                        ]}
                        """, MediaType.APPLICATION_JSON));
        server.expect(requestTo(BASE_URL + "/type/psychic"))
                .andRespond(withSuccess("""
                        {"pokemon": [
                          {"pokemon": {"name": "deoxys-attack", "url": "https://pokeapi.co/api/v2/pokemon/10001/"}, "slot": 1}
                        ]}
                        """, MediaType.APPLICATION_JSON));

        List<Pokemon> pokemons = newClient(builder).fetchCatalog();

        assertThat(pokemons).hasSize(2);
        assertThat(pokemons.get(0).types()).containsExactly("grass", "poison");
        // El id 10001 no existe en el snapshot empaquetado: llega con los tipos
        // reconstruidos desde la PokeAPI en el mismo ciclo.
        assertThat(pokemons.get(1).id()).isEqualTo(10001L);
        assertThat(pokemons.get(1).types()).containsExactly("psychic");
        server.verify();
    }

    @Test
    void fetchCatalogSucceedsWithEmptyTypesForIdMissingFromTypeUnion() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

        server.expect(requestTo(BASE_URL + "/pokemon?limit=2&offset=0"))
                .andRespond(withSuccess("""
                        {"next": null,
                         "results": [
                           {"name": "bulbasaur", "url": "https://pokeapi.co/api/v2/pokemon/1/"},
                           {"name": "missingmon", "url": "https://pokeapi.co/api/v2/pokemon/999/"}
                         ]}
                        """, MediaType.APPLICATION_JSON));
        server.expect(requestTo(BASE_URL + "/type?limit=100&offset=0"))
                .andRespond(withSuccess("""
                        {"next": null,
                         "results": [
                           {"name": "grass", "url": "https://pokeapi.co/api/v2/type/grass/"}
                         ]}
                        """, MediaType.APPLICATION_JSON));
        // El id 999 no aparece en ningún /type/*: se sirve con tipos vacíos y el
        // ciclo tiene éxito para el resto.
        server.expect(requestTo(BASE_URL + "/type/grass"))
                .andRespond(withSuccess("""
                        {"pokemon": [
                          {"pokemon": {"name": "bulbasaur", "url": "https://pokeapi.co/api/v2/pokemon/1/"}, "slot": 1}
                        ]}
                        """, MediaType.APPLICATION_JSON));

        List<Pokemon> pokemons = newClient(builder).fetchCatalog();

        assertThat(pokemons).hasSize(2);
        assertThat(pokemons.get(0).types()).containsExactly("grass");
        assertThat(pokemons.get(1).id()).isEqualTo(999L);
        assertThat(pokemons.get(1).types()).isEmpty();
        server.verify();
    }

    @Test
    void fetchCatalogRetriesTransientFailureThenSucceeds() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

        server.expect(requestTo(BASE_URL + "/pokemon?limit=2&offset=0"))
                .andRespond(withServerError());
        server.expect(requestTo(BASE_URL + "/pokemon?limit=2&offset=0"))
                .andRespond(withSuccess("""
                        {"next": "http://pokeapi.test/pokemon?limit=2&offset=2",
                         "results": [
                           {"name": "bulbasaur", "url": "https://pokeapi.co/api/v2/pokemon/1/"},
                           {"name": "ivysaur", "url": "https://pokeapi.co/api/v2/pokemon/2/"}
                         ]}
                        """, MediaType.APPLICATION_JSON));
        server.expect(requestTo(BASE_URL + "/pokemon?limit=2&offset=2"))
                .andRespond(withSuccess("""
                        {"next": null,
                         "results": [
                           {"name": "pikachu", "url": "https://pokeapi.co/api/v2/pokemon/25/"}
                         ]}
                        """, MediaType.APPLICATION_JSON));
        // El segundo intento tiene éxito: el ciclo completa también la inversión de /type.
        server.expect(requestTo(BASE_URL + "/type?limit=100&offset=0"))
                .andRespond(withSuccess("""
                        {"next": null,
                         "results": [
                           {"name": "grass", "url": "https://pokeapi.co/api/v2/type/grass/"}
                         ]}
                        """, MediaType.APPLICATION_JSON));
        server.expect(requestTo(BASE_URL + "/type/grass"))
                .andRespond(withSuccess("""
                        {"pokemon": [
                          {"pokemon": {"name": "bulbasaur", "url": "https://pokeapi.co/api/v2/pokemon/1/"}, "slot": 1}
                        ]}
                        """, MediaType.APPLICATION_JSON));

        List<Pokemon> pokemons = newClient(builder).fetchCatalog();

        assertThat(pokemons).hasSize(3);
        assertThat(pokemons.get(0).name()).isEqualTo("bulbasaur");
        assertThat(pokemons.get(2).id()).isEqualTo(25L);
        server.verify();
    }

    @Test
    void fetchCatalogPropagatesFailureAfterAllAttempts() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

        // maxAttempts=3: un fallo por intento. Al agotarse se relanza la última excepción
        // y nunca se devuelve un catálogo parcial.
        server.expect(requestTo(BASE_URL + "/pokemon?limit=2&offset=0"))
                .andRespond(withServerError());
        server.expect(requestTo(BASE_URL + "/pokemon?limit=2&offset=0"))
                .andRespond(withServerError());
        server.expect(requestTo(BASE_URL + "/pokemon?limit=2&offset=0"))
                .andRespond(withServerError());

        PokeApiClient client = newClient(builder);

        assertThatThrownBy(client::fetchCatalog).isInstanceOf(RestClientResponseException.class);
        server.verify();
    }

    @Test
    void fetchCatalogFailsWhenPokemonListIsEmptyAfterAllAttempts() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

        // maxAttempts=3: un listado vacío es fallo del ciclo, así que se repite.
        for (int attempt = 0; attempt < 3; attempt++) {
            server.expect(requestTo(BASE_URL + "/pokemon?limit=2&offset=0"))
                    .andRespond(withSuccess("""
                            {"next": null, "results": []}
                            """, MediaType.APPLICATION_JSON));
        }

        PokeApiClient client = newClient(builder);

        assertThatThrownBy(client::fetchCatalog)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("catálogo vacío");
        server.verify();
    }

    @Test
    void fetchCatalogFailsWhenTypesAreEmptyAfterAllAttempts() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

        // maxAttempts=3: el listado responde en cada intento, pero la inversión de /type
        // no produce ningún id; el ciclo falla y se reintenta completo.
        for (int attempt = 0; attempt < 3; attempt++) {
            server.expect(requestTo(BASE_URL + "/pokemon?limit=2&offset=0"))
                    .andRespond(withSuccess("""
                            {"next": null,
                             "results": [
                               {"name": "bulbasaur", "url": "https://pokeapi.co/api/v2/pokemon/1/"}
                             ]}
                            """, MediaType.APPLICATION_JSON));
            server.expect(requestTo(BASE_URL + "/type?limit=100&offset=0"))
                    .andRespond(withSuccess("""
                            {"next": null, "results": []}
                            """, MediaType.APPLICATION_JSON));
        }

        PokeApiClient client = newClient(builder);

        assertThatThrownBy(client::fetchCatalog)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("tipos de Pokémon");
        server.verify();
    }

    @Test
    void fetchCatalogFailsWhenTypeDetailFailsAfterAllAttempts() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

        // maxAttempts=3: el listado responde, pero el detalle de /type/grass falla en
        // cada intento; al agotarse los reintentos se relanza el fallo.
        for (int attempt = 0; attempt < 3; attempt++) {
            server.expect(requestTo(BASE_URL + "/pokemon?limit=2&offset=0"))
                    .andRespond(withSuccess("""
                            {"next": null,
                             "results": [
                               {"name": "bulbasaur", "url": "https://pokeapi.co/api/v2/pokemon/1/"}
                             ]}
                            """, MediaType.APPLICATION_JSON));
            server.expect(requestTo(BASE_URL + "/type?limit=100&offset=0"))
                    .andRespond(withSuccess("""
                            {"next": null,
                             "results": [
                               {"name": "grass", "url": "https://pokeapi.co/api/v2/type/grass/"}
                             ]}
                            """, MediaType.APPLICATION_JSON));
            server.expect(requestTo(BASE_URL + "/type/grass"))
                    .andRespond(withServerError());
        }

        PokeApiClient client = newClient(builder);

        assertThatThrownBy(client::fetchCatalog).isInstanceOf(RestClientResponseException.class);
        server.verify();
    }
}
