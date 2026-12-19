package com.freshloop.demo;

import com.freshloop.repository.DailySaleRepository;
import com.freshloop.repository.ProductRepository;
import com.freshloop.service.bag.BagService;
import com.freshloop.service.excel.ExcelImportService;
import com.freshloop.service.excel.ExcelTemplateService;
import com.freshloop.service.settings.SettingsService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Map;

/**
 * Если база пустая, загружает тестовую историю продаж за 180 дней и пару пакетов соседних кафе.
 * Данные идут через тот же Excel-импорт, что и настоящие отчёты, — заодно это проверка импорта.
 * Выключается свойством freshloop.demo-data=false.
 */
@Component
@ConditionalOnProperty(name = "freshloop.demo-data", havingValue = "true")
public class DemoDataLoader implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataLoader.class);

    private final DailySaleRepository sales;
    private final ProductRepository products;
    private final ExcelImportService importer;
    private final ExcelTemplateService templates;
    private final BagService bags;
    private final Clock clock;
    private final SettingsService settings;

    public DemoDataLoader(DailySaleRepository sales, ProductRepository products, ExcelImportService importer,
                          ExcelTemplateService templates, BagService bags, Clock clock, SettingsService settings) {
        this.settings = settings;
        this.sales = sales;
        this.products = products;
        this.importer = importer;
        this.templates = templates;
        this.bags = bags;
        this.clock = clock;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        if (sales.count() > 0) return;
        var s = settings.current();
        LocalDate today = LocalDate.now(clock);
        byte[] xlsx = templates.write(SampleDataGenerator.generate(today.minusDays(1), 180, 2026, s.country(), s.currency()));
        var result = importer.importFile(new ByteArrayInputStream(xlsx), "demo.xlsx");

        Map<String, Integer> usual = SampleDataGenerator.usualBakes();
        products.findAll().forEach(p -> {
            p.setUsualBake(usual.get(p.getName()));
            products.save(p);
        });

        bags.create("Булка и кофе", "круассаны, слойки", s.currency().demoPrice(500), s.currency().demoPrice(170), 3, today, LocalTime.of(19, 30));
        bags.create("Пекарня на углу", "хлеб, багеты, булочки", s.currency().demoPrice(420), s.currency().demoPrice(150), 2, today, LocalTime.of(20, 0));
        log.info("Демо-данные: загружено {} строк продаж с {} по {}", result.saved(), result.from(), result.to());
    }
}
