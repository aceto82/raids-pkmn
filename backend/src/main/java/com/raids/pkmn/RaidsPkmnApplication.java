package com.raids.pkmn;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;

import com.raids.pkmn.pokemon.adapter.out.catalog.PokemonProperties;
import com.raids.pkmn.raid.adapter.out.streaming.SseProperties;
import com.raids.pkmn.security.SecurityProperties;

@SpringBootApplication
@EnableConfigurationProperties({ SecurityProperties.class, PokemonProperties.class, SseProperties.class })
@EnableScheduling
public class RaidsPkmnApplication {

    public static void main(String[] args) {
        SpringApplication.run(RaidsPkmnApplication.class, args);
    }
}
