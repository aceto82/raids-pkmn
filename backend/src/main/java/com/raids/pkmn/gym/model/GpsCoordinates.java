package com.raids.pkmn.gym.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

public record GpsCoordinates(
    @JsonProperty("latitude")
    @JsonInclude(JsonInclude.Include.NON_NULL)
    Double latitude,

    @JsonProperty("longitude")
    @JsonInclude(JsonInclude.Include.NON_NULL)
    Double longitude
) {}
