package com.raids.pkmn.gym.controller;

import com.raids.pkmn.gym.model.GymInfoRecord;
import com.raids.pkmn.gym.response.GymPageResponse;
import com.raids.pkmn.gym.response.GymResponse;
import com.raids.pkmn.gym.service.GymService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/gyms")
public class GymController {

    private final GymService gymService;

    public GymController(GymService gymService) {
        this.gymService = gymService;
    }

    @GetMapping
    public GymPageResponse list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) Integer level) {

        if (page < 0 || size <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid pagination parameters: page must be >= 0, size must be > 0");
        }

        PageRequest pageable = PageRequest.of(page, size, Sort.by("id").ascending());
        var result = gymService.findAll(pageable, city, level);

        List<GymResponse> content = result.getContent();
        return new GymPageResponse(
                content,
                result.getTotalPages(),
                result.getTotalElements(),
                result.getNumber(),
                result.getSize()
        );
    }

    @GetMapping("/{id}")
    public GymResponse getById(@PathVariable Long id) {
        return gymService.findById(id)
                .map(GymResponse::from)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Gym with id " + id + " not found"));
    }
}