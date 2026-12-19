package com.freshloop.controller;

import com.freshloop.service.excel.TemplateSettingsService;
import com.freshloop.service.excel.TemplateSettingsService.ColumnInput;
import com.freshloop.service.excel.TemplateSettingsService.ColumnView;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Настройка столбцов шаблона Excel. */
@RestController
@RequestMapping("/api/template/columns")
public class TemplateController {

    private final TemplateSettingsService settings;

    public TemplateController(TemplateSettingsService settings) {
        this.settings = settings;
    }

    @GetMapping
    public List<ColumnView> list() {
        return settings.list();
    }

    /** Полный список столбцов в нужном порядке: [{"name": "Дата", "enabled": true}, …]. */
    @PutMapping
    public List<ColumnView> save(@RequestBody List<ColumnInput> columns) {
        return settings.save(columns);
    }

    @DeleteMapping
    public List<ColumnView> reset() {
        return settings.reset();
    }
}
