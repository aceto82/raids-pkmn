package com.raids.pkmn.gym.service;

import com.raids.pkmn.gym.model.GymInfoRecord;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.DefaultResourceLoader;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GymDataLoaderTest {

    private static final String SAMPLE_JSON = """
        [
          {
            "name": "Central Plaza Gym",
            "address": "123 Main St",
            "city": "Madrid",
            "raidLevel": 5,
            "coordinates": { "latitude": 40.4168, "longitude": -3.7038 }
          },
          {
            "name": "Riverside Arena",
            "address": "45 River Rd",
            "city": "Barcelona",
            "raidLevel": 4,
            "coordinates": { "latitude": 41.3851, "longitude": 2.1734 }
          },
          {
            "name": "Tokyo Tower Gym",
            "address": "2 Chome-4-1 Shibakoen",
            "city": "Tokyo",
            "raidLevel": 3,
            "coordinates": { "latitude": 35.6586, "longitude": 139.7454 }
          }
        ]
        """;

    @Test
    void shouldLoadExactlyThreeGyms() {
        // Mock ResourceLoader returning a ByteArrayResource with SAMPLE_JSON
        ResourceLoader mockLoader = new ResourceLoader() {
            @Override
            public Resource getResource(String location) {
                return new ByteArrayResource(SAMPLE_JSON.getBytes(StandardCharsets.UTF_8)) {
                    @Override
                    public String getDescription() {
                        return "Mocked gyms.json";
                    }
                };
            }

            @Override
            public ClassLoader getClassLoader() {
                return getClass().getClassLoader();
            }
        };

        GymDataLoader loader = new GymDataLoader(mockLoader);
        List<GymInfoRecord> gyms = loader.getAllGyms();

        assertEquals(3, gyms.size(), "Data loader should parse exactly three gyms");
        assertEquals("Central Plaza Gym", gyms.get(0).name());
        assertEquals("Riverside Arena", gyms.get(1).name());
        assertEquals("Tokyo Tower Gym", gyms.get(2).name());
    }

    @Test
    void shouldReturnImmutableList() {
        ResourceLoader mockLoader = new ResourceLoader() {
            @Override
            public Resource getResource(String location) {
                return new ByteArrayResource(SAMPLE_JSON.getBytes(StandardCharsets.UTF_8));
            }

            @Override
            public ClassLoader getClassLoader() {
                return getClass().getClassLoader();
            }
        };

        GymDataLoader loader = new GymDataLoader(mockLoader);
        assertThrows(UnsupportedOperationException.class,
                () -> loader.getAllGyms().add(null),
                "Returned list must be immutable");
    }
}
