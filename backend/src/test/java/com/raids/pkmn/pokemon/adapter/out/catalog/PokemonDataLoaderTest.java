package com.raids.pkmn.pokemon.adapter.out.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.time.Duration;
import java.util.List;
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
        server.expect(requestTo(BASE_URL + "/pokemon?limit=2&offset=0"))
                .andRespond(withSuccess("""
                        {"next": null,
                         "results": [
                           {"name": "bulbasaur", "url": "https://pokeapi.co/api/v2/pokemon/1/"}
                         ]}
                        """, MediaType.APPLICATION_JSON));

        // Recurso de tipos con claves válidas y no numéricas mezcladas ("abc").
        PokemonDataLoader loader = newLoader(builder, "classpath:test-pokemon-types.json");
        loader.load(); // no lanza: la clave inválida se descarta con un warning
        loader.refreshFromPokeApi();

        // El refresco lee los tipos del mapa: id 1 válido conserva grass/poison; si la
        // clave inválida hubiera desechado todo el mapa, los tipos quedarían vacíos.
        assertThat(loader.getPokemons()).hasSize(1);
        assertThat(loader.getPokemons().get(0).types()).containsExactly("grass", "poison");
        server.verify();
    }
}
