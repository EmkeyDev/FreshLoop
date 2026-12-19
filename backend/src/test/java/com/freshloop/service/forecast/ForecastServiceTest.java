package com.freshloop.service.forecast;

import com.freshloop.service.settings.Currency;
import com.freshloop.service.settings.Region.Country;
import com.freshloop.demo.SampleDataGenerator;
import com.freshloop.repository.DailySaleRepository;
import com.freshloop.repository.ProductRepository;
import com.freshloop.service.excel.ExcelImportService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class ForecastServiceTest {

    @Autowired ExcelImportService importer;
    @Autowired ForecastService forecast;
    @Autowired DailySaleRepository sales;
    @Autowired ProductRepository products;

    @BeforeEach
    void clean() {
        sales.deleteAll();
        products.deleteAll();
    }

    @Test
    void learnsWeekdayPatternAndAdvisesLessThanUsual() {
        importer.importRows(SampleDataGenerator.generate(LocalDate.of(2026, 12, 18), 180, 7, Country.KG, Currency.KGS));
        products.findAll().forEach(p -> { p.setUsualBake(SampleDataGenerator.usualBakes().get(p.getName())); products.save(p); });

        var monday = forecast.forecast(LocalDate.of(2026, 12, 21), null, -5, false, 0.6);
        var saturday = forecast.forecast(LocalDate.of(2026, 12, 26), null, -5, false, 0.6);
        var cr = croissant(monday);
        var crSat = croissant(saturday);

        assertEquals("ridge", cr.method());
        assertTrue(cr.recommended() < 42, "в понедельник совет меньше обычных 42: " + cr.recommended());
        assertTrue(crSat.expectedDemand() > cr.expectedDemand(), "в субботу спрос выше, чем в понедельник");
        assertTrue(cr.meanAbsError() < 6, "ошибка модели разумная: " + cr.meanAbsError());
    }

    private static ForecastService.Item croissant(ForecastService.Forecast f) {
        return f.items().stream().filter(i -> i.product().equals("Круассан")).findFirst().orElseThrow();
    }
}
