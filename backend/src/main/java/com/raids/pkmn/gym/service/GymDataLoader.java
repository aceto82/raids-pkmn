package com.raids.pkmn.gym.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.raids.pkmn.gym.model.GymInfoRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.List;

@Component
public class GymDataLoader {

    private static final Logger log = LoggerFactory.getLogger(GymDataLoader.class);

    private final List<GymInfoRecord> gyms;

    public GymDataLoader(ResourceLoader resourceLoader) {
        try {
            var resource = resourceLoader.getResource("classpath:gyms.json");
            var mapper = new ObjectMapper();
            List<GymInfoRecord> records = mapper.readValue(resource.getInputStream(),
                    mapper.getTypeFactory().constructCollectionType(List.class, GymInfoRecord.class));
            this.gyms = List.copyOf(records);
            log.info("Loaded {} gyms from gyms.json", this.gyms.size());
        } catch (IOException e) {
            throw new RuntimeException("Failed to load gym data from gyms.json", e);
        }
    }

    public List<GymInfoRecord> getAllGyms() {
        return gyms;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        log.info("Gym data is ready: {} gyms available", gyms.size());
    }
}
