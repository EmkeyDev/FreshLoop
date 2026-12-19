package com.freshloop.controller;

import com.freshloop.service.shift.ShiftReportService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.Clock;
import java.time.LocalDate;

/** Отчёт за смену: GET — форма за день (по умолчанию сегодня), PUT — отправить. */
@RestController
@RequestMapping("/api/shift-report")
public class ShiftReportController {

    private final ShiftReportService reports;
    private final Clock clock;

    public ShiftReportController(ShiftReportService reports, Clock clock) {
        this.reports = reports;
        this.clock = clock;
    }

    @GetMapping
    public ShiftReportService.Report get(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return reports.get(date != null ? date : LocalDate.now(clock));
    }

    @PutMapping
    public ShiftReportService.Result submit(@RequestBody ShiftReportService.ReportInput body) {
        return reports.submit(body, LocalDate.now(clock));
    }
}
