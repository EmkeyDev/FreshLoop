package com.freshloop.service.excel;

import com.freshloop.service.settings.Currency;
import com.freshloop.service.settings.Region.Country;
import com.freshloop.demo.SampleDataGenerator;
import com.freshloop.repository.DailySaleRepository;
import com.freshloop.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class ExcelImportServiceTest {

    @Autowired ExcelImportService importer;
    @Autowired ExcelTemplateService templates;
    @Autowired DailySaleRepository sales;
    @Autowired ProductRepository products;

    @BeforeEach
    void clean() {
        sales.deleteAll();
        products.deleteAll();
    }

    @Test
    void importsGeneratedExcelAndDoesNotDuplicateOnSecondUpload() throws Exception {
        byte[] xlsx = templates.write(SampleDataGenerator.generate(LocalDate.of(2026, 12, 18), 60, 1, Country.KG, Currency.KGS));
        var first = importer.importFile(new ByteArrayInputStream(xlsx), "sales.xlsx");
        assertEquals(240, first.saved());
        assertEquals(240, first.created());
        assertTrue(first.errors().isEmpty(), first.errors().toString());
        assertEquals(4, first.newProducts().size());

        var second = importer.importFile(new ByteArrayInputStream(xlsx), "sales.xlsx");
        assertEquals(0, second.created());
        assertEquals(240, second.updated());
        assertEquals(240, sales.count());
    }

    @Test
    void csvWithOtherColumnNamesTotalsRowAndBadLine() throws Exception {
        String csv = """
                Отчёт о продажах за период
                Наименование;Дата;Кол-во;Цена
                Круассан;01.12.2026;20;900
                Круассан;01.12.2026;5;900
                Сэндвич;01.12.2026;abc;1500
                Итого;;25;
                """;
        var r = importer.importFile(new ByteArrayInputStream(csv.getBytes(StandardCharsets.UTF_8)), "kassa.csv");
        assertEquals(1, r.saved());              // два чека круассанов сложены в одну строку
        assertEquals(1, r.errors().size());      // «abc» — ошибка с номером строки
        assertEquals(5, r.errors().get(0).row());
        assertEquals(25, sales.findAll().get(0).getSold());
    }

    @Test
    void parsesCommonDateAndNumberFormats() {
        assertEquals(LocalDate.of(2026, 12, 1), ExcelImportService.parseDate("01.12.2026"));
        assertEquals(LocalDate.of(2026, 12, 1), ExcelImportService.parseDate("2026-12-01"));
        assertEquals(LocalDate.of(2026, 12, 1), ExcelImportService.parseDate("1.12.26"));
        assertEquals(1500, ExcelImportService.number("1 500 ₸", "Цена"));
        assertEquals(3, ExcelImportService.number("2,6", "Продано"));
    }
}
