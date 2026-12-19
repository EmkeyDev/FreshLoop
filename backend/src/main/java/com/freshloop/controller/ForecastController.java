package com.freshloop.controller;

import com.freshloop.model.Weather;
import com.freshloop.service.forecast.ForecastService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Clock;
import java.time.LocalDate;

/** Совет, сколько готовить. Пример: GET /api/forecast?weather=RAIN&temperature=-5&buffer=0.6 */
@RestController
@RequestMapping("/api/forecast")
public class ForecastController {

    private final ForecastService forecast;
    private final Clock clock;

    public ForecastController(ForecastService forecast, Clock clock) {
        this.forecast = forecast;
        this.clock = clock;
    }

    @GetMapping
    public ForecastService.Forecast get(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) Weather weather,
            @RequestParam(required = false) Integer temperature,
            @RequestParam(required = false) Boolean holiday,
            @RequestParam(defaultValue = "0.6") double buffer) {
        LocalDate day = date != null ? date : LocalDate.now(clock).plusDays(1);
        return forecast.forecast(day, weather, temperature, holiday, Math.max(0, Math.min(buffer, 3)));
    }
}
