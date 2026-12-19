package com.freshloop.controller;

import com.freshloop.service.settings.SettingsService;
import com.freshloop.service.settings.SettingsService.Options;
import com.freshloop.service.settings.SettingsService.SettingsInput;
import com.freshloop.service.settings.SettingsService.SettingsView;
import org.springframework.web.bind.annotation.*;

/** Настройки кафе: название, город, валюта, автоматическая погода. */
@RestController
@RequestMapping("/api/settings")
public class SettingsController {

    private final SettingsService settings;

    public SettingsController(SettingsService settings) {
        this.settings = settings;
    }

    @GetMapping
    public SettingsView get() {
        return settings.view();
    }

    @PutMapping
    public SettingsView save(@RequestBody SettingsInput body) {
        return settings.save(body);
    }

    @GetMapping("/options")
    public Options options() {
        return settings.options();
    }
}
