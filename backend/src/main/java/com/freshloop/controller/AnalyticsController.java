package com.freshloop.controller;

import com.freshloop.service.analytics.AnalyticsService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Сводка за период и сравнение с предыдущим таким же периодом. 204 — данных ещё нет. */
@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {

    private final AnalyticsService analytics;

    public AnalyticsController(AnalyticsService analytics) {
        this.analytics = analytics;
    }

    @GetMapping
    public ResponseEntity<AnalyticsService.Summary> summary(@RequestParam(defaultValue = "30") int days) {
        return analytics.summary(Math.max(7, Math.min(days, 365)))
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.noContent().build());
    }
}
