package com.raids.pkmn.pokemon.adapter.out.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.DefaultResourceLoader;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import com.raids.pkmn.pokemon.domain.Pokemon;

import tools.jackson.databind.ObjectMapper;

/**
 * Test unitario de {@link PokemonDataLoader}: el arranque carga el snapshot empaquetado
 * sin llamadas de red y el refresco desde la PokeAPI reemplaza el catálogo al éxito, lo
 * conserva al fallar agotando los reintentos o lo recupera ante un fallo transitorio
 * (changes speed-up-pokemon-catalog-loading y periodic-pokemon-catalog-refresh).
 */
class PokemonDataLoaderTest {

    private static final String BASE_URL = "http://pokeapi.test";
    private static final String SPRITES_BASE =
            "https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/other/official-artwork/";
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private PokemonDataLoader newLoader(RestClient.Builder builder) {
        return newLoader(builder, "classpath:pokemon-types.json");
    }

    private PokemonDataLoader newLoader(RestClient.Builder builder, String typesResource) {
        return new PokemonDataLoader(new DefaultResourceLoader(), OBJECT_MAPPER,
                new PokemonProperties(
                        new PokemonProperties.Api(BASE_URL, 2, Duration.ofSeconds(2), Duration.ofSeconds(5),
                                true, Duration.ofHours(6), 3, Duration.ofMillis(1)),
                        new PokemonProperties.Data("classpath:test-pokemons.json", typesResource)),
                builder.baseUrl(BASE_URL).build());
    }

    @Test
    void loadsSnapshotAtStartupWithoutNetworkCalls() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

        PokemonDataLoader loader = newLoader(builder);
        loader.load();

        assertThat(loader.getPokemons()).isNotEmpty();
        assertThat(loader.getPokemons().get(0).name()).isEqualTo("bulbasaur");
        assertThat(loader.getPokemons().get(0).types()).containsExactly("grass", "poison");
        server.verify(); // el arranque no hace ninguna llamada HTTP
    }

    @Test
    void refreshReplacesCatalogWithPokeApiData() {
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

        PokemonDataLoader loader = newLoader(builder);
        loader.load();
        loader.refreshFromPokeApi();

        List<Pokemon> pokemons = loader.getPokemons();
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
    void refreshFailureKeepsSnapshotAfterAllAttempts() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

        // maxAttempts=3 (newLoader): un fallo por intento, todos contra el mismo endpoint.
        server.expect(requestTo(BASE_URL + "/pokemon?limit=2&offset=0"))
                .andRespond(withServerError());
        server.expect(requestTo(BASE_URL + "/pokemon?limit=2&offset=0"))
                .andRespond(withServerError());
        server.expect(requestTo(BASE_URL + "/pokemon?limit=2&offset=0"))
                .andRespond(withServerError());

        PokemonDataLoader loader = newLoader(builder);
        loader.load();
        loader.refreshFromPokeApi();

        assertThat(loader.getPokemons()).isNotEmpty();
        assertThat(loader.getPokemons().get(0).name()).isEqualTo("bulbasaur");
        assertThat(loader.getPokemons().get(0).types()).containsExactly("grass", "poison");
        server.verify();
    }

    @Test
    void refreshRetriesTransientFailureThenSucceeds() {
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

        PokemonDataLoader loader = newLoader(builder);
        loader.load();
        loader.refreshFromPokeApi();

        List<Pokemon> pokemons = loader.getPokemons();
        assertThat(pokemons).hasSize(3);
        assertThat(pokemons.get(0).name()).isEqualTo("bulbasaur");
        assertThat(pokemons.get(2).id()).isEqualTo(25L);
        server.verify();
    }

    @Test
    void concurrentRefreshIsSkippedByOverlapGuard() throws Exception {
        RestClient.Builder builder = RestClient.builder();
        CountDownLatch firstRequestStarted = new CountDownLatch(1);
        CountDownLatch releaseFirstRequest = new CountDownLatch(1);
        ClientHttpRequestInterceptor blocker = (request, body, execution) -> {
            firstRequestStarted.countDown();
            try {
                releaseFirstRequest.await();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            return execution.execute(request, body);
        };
        builder.requestInterceptor(blocker);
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
                           {"name": "grass", "url": "https://pokeapi.co/api/v2/type/grass/"}
                         ]}
                        """, MediaType.APPLICATION_JSON));
        server.expect(requestTo(BASE_URL + "/type/grass"))
                .andRespond(withSuccess("""
                        {"pokemon": [
                          {"pokemon": {"name": "bulbasaur", "url": "https://pokeapi.co/api/v2/pokemon/1/"}, "slot": 1}
                        ]}
                        """, MediaType.APPLICATION_JSON));

        PokemonDataLoader loader = newLoader(builder);
        loader.load();

        Thread first = new Thread(loader::refreshFromPokeApi, "refresh-first");
        first.start();
        assertThat(firstRequestStarted.await(5, TimeUnit.SECONDS)).isTrue();

        // Segunda invocación concurrente: la guarda la descarta sin llegar a HTTP.
        Thread second = new Thread(loader::refreshFromPokeApi, "refresh-second");
        second.start();
        second.join(2000);
        assertThat(second.isAlive()).isFalse();

        releaseFirstRequest.countDown();
        first.join(5000);
        assertThat(first.isAlive()).isFalse();
        assertThat(loader.getPokemons()).hasSize(1);
        server.verify(); // exactamente una obtención del catálogo
    }

    @Test
    void loadToleratesNonNumericTypeKeysAndKeepsValidOnes() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

        // Recurso de tipos con claves válidas y no numéricas mezcladas ("abc").
        PokemonDataLoader loader = newLoader(builder, "classpath:test-pokemon-types.json");
        loader.load(); // no lanza: la clave inválida se descarta con un warning

        // La tolerancia se observa en el arranque: el recurso defectuoso no impide
        // cargar el snapshot intacto. Desde el change refresh-pokemon-types-from-pokeapi
        // el refresco ya no lee el mapa empaquetado (reconstruye los tipos desde /type),
        // por lo que este test deja de ejercitar el refresco.
        assertThat(loader.getPokemons()).hasSize(1);
        assertThat(loader.getPokemons().get(0).types()).containsExactly("grass", "poison");
        server.verify(); // el arranque no hace llamadas HTTP
    }

    @Test
    void fetchTypesInvertsTypeEndpointsOrderedBySlot() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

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

        PokemonDataLoader loader = newLoader(builder);

        Map<Long, List<String>> types = loader.fetchTypesFromPokeApi();

        assertThat(types).containsEntry(1L, List.of("grass", "poison"));
        server.verify();
    }

    @Test
    void refreshFailsWhenTypesAreEmptyAndKeepsPreviousState() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

        // maxAttempts=3: cada intento repite el ciclo completo. El listado responde, pero
        // la inversión de /type no produce ningún id: el ciclo falla y se conservan el
        // catálogo y los tipos anteriores.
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

        PokemonDataLoader loader = newLoader(builder);
        loader.load();
        loader.refreshFromPokeApi();

        assertThat(loader.getPokemons()).hasSize(1);
        assertThat(loader.getPokemons().get(0).name()).isEqualTo("bulbasaur");
        assertThat(loader.getPokemons().get(0).types()).containsExactly("grass", "poison");
        server.verify();
    }

    @Test
    void refreshGivesNewIdsTheirTypesFromPokeApi() {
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

        PokemonDataLoader loader = newLoader(builder);
        loader.load();
        loader.refreshFromPokeApi();

        List<Pokemon> pokemons = loader.getPokemons();
        assertThat(pokemons).hasSize(2);
        assertThat(pokemons.get(0).types()).containsExactly("grass", "poison");
        // El id 10001 no existe en el recurso empaquetado de tipos: tras el refresco
        // llega con los tipos reconstruidos desde la PokeAPI.
        assertThat(pokemons.get(1).id()).isEqualTo(10001L);
        assertThat(pokemons.get(1).types()).containsExactly("psychic");
        server.verify();
    }

    @Test
    void refreshFailsWhenTypeDetailFailsAndKeepsPreviousState() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

        // maxAttempts=3: el listado responde, pero el detalle de /type/grass falla en
        // cada intento; al agotarse los reintentos se conservan catálogo y tipos.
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

        PokemonDataLoader loader = newLoader(builder);
        loader.load();
        loader.refreshFromPokeApi();

        assertThat(loader.getPokemons()).hasSize(1);
        assertThat(loader.getPokemons().get(0).name()).isEqualTo("bulbasaur");
        assertThat(loader.getPokemons().get(0).types()).containsExactly("grass", "poison");
        server.verify();
    }

    @Test
    void refreshSucceedsWithEmptyTypesForIdMissingFromTypeUnion() {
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
        // refresco tiene éxito para el resto.
        server.expect(requestTo(BASE_URL + "/type/grass"))
                .andRespond(withSuccess("""
                        {"pokemon": [
                          {"pokemon": {"name": "bulbasaur", "url": "https://pokeapi.co/api/v2/pokemon/1/"}, "slot": 1}
                        ]}
                        """, MediaType.APPLICATION_JSON));

        PokemonDataLoader loader = newLoader(builder);
        loader.load();
        loader.refreshFromPokeApi();

        List<Pokemon> pokemons = loader.getPokemons();
        assertThat(pokemons).hasSize(2);
        assertThat(pokemons.get(0).types()).containsExactly("grass");
        assertThat(pokemons.get(1).id()).isEqualTo(999L);
        assertThat(pokemons.get(1).types()).isEmpty();
        server.verify();
    }
}
