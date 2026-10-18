package com.raids.pkmn.gym.data;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.DefaultResourceLoader;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;

import com.raids.pkmn.gym.model.GymInfoRecord;

import tools.jackson.databind.json.JsonMapper;

/**
 * Test unitario de {@link GymDataLoader} con un recurso simulado en memoria.
 */
class GymDataLoaderTest {

    private static final String GYMS_JSON = """
            [
              {
                "id": 1,
                "name": "Gimnasio Uno",
                "address": "Calle A 1",
                "city": "Madrid",
                "raidLevel": 5,
                "coordinates": { "latitude": 40.4, "longitude": -3.7 }
              },
              {
                "id": 2,
                "name": "Gimnasio Dos",
                "address": "Calle B 2",
                "city": "Tokyo",
                "raidLevel": 3,
                "coordinates": { "latitude": 35.7, "longitude": 139.8 }
              },
              {
                "id": 3,
                "name": "Gimnasio Tres",
                "address": "Calle C 3",
                "city": "Lisboa",
                "raidLevel": 4,
                "coordinates": { "latitude": 38.7, "longitude": -9.1 }
              }
            ]
            """;

    @Test
    void loadsExactlyThreeItemsFromMockResource() {
        Resource mockResource = new ByteArrayResource(GYMS_JSON.getBytes(StandardCharsets.UTF_8));
        ResourceLoader mockResourceLoader = new DefaultResourceLoader() {
            @Override
            public Resource getResource(String location) {
                return mockResource;
            }
        };
        GymDataLoader dataLoader = new GymDataLoader(mockResourceLoader, JsonMapper.builder().build(),
                "classpath:gyms.json");

        dataLoader.load();

        List<GymInfoRecord> gyms = dataLoader.getGyms();
        assertThat(gyms).hasSize(3);
        assertThat(gyms.get(0).id()).isEqualTo(1L);
        assertThat(gyms.get(0).name()).isEqualTo("Gimnasio Uno");
        assertThat(gyms.get(0).city()).isEqualTo("Madrid");
        assertThat(gyms.get(0).raidLevel()).isEqualTo(5);
        assertThat(gyms.get(0).coordinates().latitude()).isEqualTo(40.4);
        assertThat(gyms.get(0).coordinates().longitude()).isEqualTo(-3.7);
    }

    @Test
    void loadsRealClasspathResourceAtStartup() {
        GymDataLoader dataLoader = new GymDataLoader(new DefaultResourceLoader(),
                JsonMapper.builder().build(), "classpath:gyms.json");

        dataLoader.load();

        assertThat(dataLoader.getGyms()).hasSizeGreaterThanOrEqualTo(3);
    }
}
