package com.freshloop.controller;

import com.freshloop.service.weather.WeatherService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Clock;
import java.time.LocalDate;

/** Погода в городе кафе: GET /api/weather?date=2026-12-19. 204 — погода выключена или недоступна. */
@RestController
@RequestMapping("/api/weather")
public class WeatherController {

    private final WeatherService weather;
    private final Clock clock;

    public WeatherController(WeatherService weather, Clock clock) {
        this.weather = weather;
        this.clock = clock;
    }

    @GetMapping
    public ResponseEntity<WeatherService.DayWeather> get(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return weather.forDate(date != null ? date : LocalDate.now(clock))
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.noContent().build());
    }
}
