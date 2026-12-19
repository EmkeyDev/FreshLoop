package com.freshloop.service.weather;

import com.freshloop.model.Weather;
import com.freshloop.service.settings.Region.City;
import com.freshloop.service.settings.SettingsService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.*;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Погода в городе кафе за день: прошлые дни, сегодня и прогноз до 2 недель вперёд.
 * Источник — Open-Meteo (бесплатно, без ключа); туда уходят только координаты города и дата.
 * Если сервис недоступен — пусто, и кафе вводит погоду вручную.
 */
@Service
public class WeatherService {

    public record DayWeather(LocalDate date, Weather weather, Integer temperature, String city) {
    }

    record Daily(List<String> time, List<Integer> weather_code, List<Double> temperature_2m_max, List<Double> temperature_2m_min) {
    }

    record Response(Daily daily) {
    }

    private record Cached(Optional<DayWeather> value, Instant until) {
    }

    private static final Logger log = LoggerFactory.getLogger(WeatherService.class);
    private static final int FORECAST_PAST_DAYS = 90;
    private static final int FORECAST_AHEAD_DAYS = 15;

    private final SettingsService settings;
    private final Clock clock;
    private final boolean enabled;
    private final RestClient http;
    private final Map<String, Cached> cache = new ConcurrentHashMap<>();

    public WeatherService(SettingsService settings, Clock clock,
                          @Value("${freshloop.weather.enabled:true}") boolean enabled) {
        this.settings = settings;
        this.clock = clock;
        this.enabled = enabled;
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build());
        factory.setReadTimeout(Duration.ofSeconds(5));
        this.http = RestClient.builder().requestFactory(factory).build();
    }

    /** Погода за день, если автоматическая погода включена и сервис ответил. */
    public Optional<DayWeather> forDate(LocalDate date) {
        var s = settings.current();
        if (!enabled || !s.autoWeather()) return Optional.empty();
        City city = s.city();
        LocalDate today = LocalDate.now(clock);
        if (date.isAfter(today.plusDays(FORECAST_AHEAD_DAYS))) return Optional.empty();

        String key = city.id() + "|" + date;
        Cached hit = cache.get(key);
        if (hit != null && hit.until().isAfter(Instant.now())) return hit.value();

        Optional<DayWeather> value = fetch(city, date, today);
        // Прошлое не меняется — держим сутки; прогноз обновляем раз в час; при ошибке пробуем снова через 5 минут
        Duration ttl = value.isEmpty() ? Duration.ofMinutes(5) : date.isBefore(today) ? Duration.ofHours(24) : Duration.ofHours(1);
        cache.put(key, new Cached(value, Instant.now().plus(ttl)));
        return value;
    }

    private Optional<DayWeather> fetch(City city, LocalDate date, LocalDate today) {
        String base = date.isBefore(today.minusDays(FORECAST_PAST_DAYS))
                ? "https://archive-api.open-meteo.com/v1/archive"
                : "https://api.open-meteo.com/v1/forecast";
        String url = String.format(Locale.ROOT,
                "%s?latitude=%.3f&longitude=%.3f&daily=weather_code,temperature_2m_max,temperature_2m_min&timezone=%s&start_date=%s&end_date=%s",
                base, city.latitude(), city.longitude(), city.zone(), date, date);
        try {
            Response r = http.get().uri(url).retrieve().body(Response.class);
            Daily d = r == null ? null : r.daily();
            if (d == null || d.time() == null || d.time().isEmpty()) return Optional.empty();
            Integer code = first(d.weather_code());
            Double max = first(d.temperature_2m_max()), min = first(d.temperature_2m_min());
            Integer temp = max == null || min == null ? null : (int) Math.round((max + min) / 2);
            Weather w = code == null ? null : fromCode(code);
            if (w == null && temp == null) return Optional.empty();
            return Optional.of(new DayWeather(date, w, temp, city.name()));
        } catch (RuntimeException e) {
            log.warn("Погода для {} на {} недоступна: {}", city.name(), date, e.getMessage());
            return Optional.empty();
        }
    }

    /** Код погоды WMO → наши три вида: ясно, облачно, осадки (дождь, снег, гроза). */
    static Weather fromCode(int code) {
        if (code <= 1) return Weather.SUN;
        if (code <= 48) return Weather.CLOUD;
        return Weather.RAIN;
    }

    private static <T> T first(List<T> list) {
        return list == null || list.isEmpty() ? null : list.getFirst();
    }
}
