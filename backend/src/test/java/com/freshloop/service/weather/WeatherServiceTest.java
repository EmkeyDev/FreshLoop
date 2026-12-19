package com.freshloop.service.weather;

import com.freshloop.model.Weather;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WeatherServiceTest {

    @Test
    void mapsWmoCodes() {
        assertEquals(Weather.SUN, WeatherService.fromCode(0));
        assertEquals(Weather.SUN, WeatherService.fromCode(1));
        assertEquals(Weather.CLOUD, WeatherService.fromCode(3));
        assertEquals(Weather.CLOUD, WeatherService.fromCode(45));
        assertEquals(Weather.RAIN, WeatherService.fromCode(61));
        assertEquals(Weather.RAIN, WeatherService.fromCode(73));  // снег — тоже осадки
        assertEquals(Weather.RAIN, WeatherService.fromCode(95));
    }
}
