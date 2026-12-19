package com.freshloop.controller;

import com.freshloop.service.excel.ExcelImportService;
import com.freshloop.service.excel.ExcelImportService.ImportResult;
import com.freshloop.service.excel.ExcelTemplateService;
import com.freshloop.service.excel.TemplateSettingsService;
import com.freshloop.service.settings.SettingsService;
import com.freshloop.demo.SampleDataGenerator;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDate;

/** Загрузка отчётов о продажах и скачивание шаблона. */
@RestController
@RequestMapping("/api/import")
public class ImportController {

    private static final MediaType XLSX =
            MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final ExcelImportService importer;
    private final ExcelTemplateService templates;
    private final TemplateSettingsService settings;
    private final SettingsService cafe;
    private final Clock clock;

    public ImportController(ExcelImportService importer, ExcelTemplateService templates,
                            TemplateSettingsService settings, SettingsService cafe, Clock clock) {
        this.cafe = cafe;
        this.importer = importer;
        this.templates = templates;
        this.settings = settings;
        this.clock = clock;
    }

    /** Загрузить .xlsx, .xls или .csv. Ответ — сколько строк сохранено и какие строки с ошибками. */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ImportResult upload(@RequestParam("file") MultipartFile file) throws IOException {
        if (file.isEmpty()) throw new IllegalArgumentException("Файл пустой");
        return importer.importFile(file.getInputStream(), file.getOriginalFilename());
    }

    /** Шаблон FreshLoop со столбцами, которые настроило кафе, двумя строками-примерами и листом-инструкцией. */
    @GetMapping("/template")
    public ResponseEntity<byte[]> template() {
        return xlsx(templates.template(settings.enabledNames(), cafe.current().currency()), "freshloop-shablon.xlsx");
    }

    /** Тестовые продажи выдуманного кафе за полгода — для проверки импорта и прогноза. */
    @GetMapping("/sample")
    public ResponseEntity<byte[]> sample(@RequestParam(defaultValue = "180") int days) {
        LocalDate yesterday = LocalDate.now(clock).minusDays(1);
        return xlsx(templates.write(SampleDataGenerator.generate(yesterday, Math.min(days, 730), 2026, cafe.current().country(), cafe.current().currency())), "freshloop-test-prodazhi.xlsx");
    }

    private static ResponseEntity<byte[]> xlsx(byte[] body, String name) {
        return ResponseEntity.ok()
                .contentType(XLSX)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(name, StandardCharsets.UTF_8).build().toString())
                .body(body);
    }
}
