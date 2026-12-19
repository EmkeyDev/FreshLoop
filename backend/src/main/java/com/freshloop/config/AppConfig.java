package com.freshloop.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import com.freshloop.service.settings.CafeClock;

import java.time.ZoneId;

@Configuration
public class AppConfig {

    /** «Сегодня» и «завтра» считаем по времени кафе, а не сервера. Пояс уточняется по городу из настроек. */
    @Bean
    public CafeClock clock(@Value("${freshloop.zone:Asia/Bishkek}") String zone) {
        return new CafeClock(ZoneId.of(zone));
    }

    /** Разрешаем фронтенду на Vite обращаться к API напрямую (обычно хватает прокси из vite.config.js). */
    @Bean
    public WebMvcConfigurer cors(@Value("${freshloop.frontend-url:http://localhost:5173}") String frontend) {
        return new WebMvcConfigurer() {
            @Override
            public void addCorsMappings(CorsRegistry registry) {
                registry.addMapping("/api/**").allowedOrigins(frontend).allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE");
            }
        };
    }
}
