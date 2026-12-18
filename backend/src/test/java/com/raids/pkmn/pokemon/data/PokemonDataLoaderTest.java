package com.raids.pkmn.pokemon.data;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.DefaultResourceLoader;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import com.raids.pkmn.pokemon.model.PokemonInfoRecord;

import tools.jackson.databind.ObjectMapper;

/**
 * Test unitario de {@link PokemonDataLoader}: el arranque carga el snapshot empaquetado
 * sin llamadas de red y el refresco desde la PokeAPI reemplaza el catálogo al éxito o lo
 * conserva al fallar (change speed-up-pokemon-catalog-loading).
 */
class PokemonDataLoaderTest {

    private static final String BASE_URL = "http://pokeapi.test";
    private static final String SPRITES_BASE =
            "https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/other/official-artwork/";
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private PokemonDataLoader newLoader(RestClient.Builder builder) {
        return new PokemonDataLoader(new DefaultResourceLoader(), OBJECT_MAPPER,
                new PokemonProperties(
                        new PokemonProperties.Api(BASE_URL, 2, Duration.ofSeconds(2), Duration.ofSeconds(5), false),
                        new PokemonProperties.Data("classpath:test-pokemons.json", "classpath:pokemon-types.json")),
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

        List<PokemonInfoRecord> pokemons = loader.getPokemons();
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
    void refreshFailureKeepsSnapshot() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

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
}
