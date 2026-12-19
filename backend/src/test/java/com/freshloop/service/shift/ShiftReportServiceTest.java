package com.freshloop.service.shift;

import com.freshloop.model.Product;
import com.freshloop.model.Weather;
import com.freshloop.repository.DailySaleRepository;
import com.freshloop.repository.ProductRepository;
import com.freshloop.service.shift.ShiftReportService.LineInput;
import com.freshloop.service.shift.ShiftReportService.ReportInput;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class ShiftReportServiceTest {

    @Autowired ShiftReportService reports;
    @Autowired ProductRepository products;
    @Autowired DailySaleRepository sales;

    final LocalDate today = LocalDate.of(2026, 12, 18);
    Product croissant, muffin;

    @BeforeEach
    void setUp() {
        sales.deleteAll();
        products.deleteAll();
        croissant = products.save(new Product("Круассан", 900));
        muffin = products.save(new Product("Маффин", 800));
    }

    @Test
    void savesShiftAndComputesLeftoverWhenNotGiven() {
        var result = reports.submit(new ReportInput(today, Weather.RAIN, 2, List.of(
                new LineInput(croissant.getId(), 40, 34, null),   // остаток посчитается: 6
                new LineInput(muffin.getId(), null, null, null))), today); // маффин не пекли — пропуск

        assertEquals(1, result.products());
        assertEquals(6, result.leftover());
        assertEquals(6 * 900, result.leftoverValue());

        var report = reports.get(today);
        assertTrue(report.submitted());
        assertEquals(Weather.RAIN, report.weather());
        var line = report.lines().stream().filter(l -> l.productId() == croissant.getId()).findFirst().orElseThrow();
        assertEquals(34, line.sold());
        assertEquals(6, line.wasted());
    }

    @Test
    void resubmittingSameDayOverwrites() {
        reports.submit(new ReportInput(today, null, null, List.of(new LineInput(croissant.getId(), 40, 34, 6))), today);
        reports.submit(new ReportInput(today, null, null, List.of(new LineInput(croissant.getId(), 40, 38, 2))), today);
        assertEquals(1, sales.count());
        assertEquals(38, sales.findAll().getFirst().getSold());
    }

    @Test
    void rejectsBadInput() {
        assertThrows(IllegalArgumentException.class, () -> reports.submit(
                new ReportInput(today.plusDays(1), null, null, List.of(new LineInput(croissant.getId(), 1, 1, 0))), today));
        assertThrows(IllegalArgumentException.class, () -> reports.submit(
                new ReportInput(today, null, null, List.of(new LineInput(croissant.getId(), 10, null, 0))), today));
        assertThrows(IllegalArgumentException.class, () -> reports.submit(
                new ReportInput(today, null, null, List.of(new LineInput(croissant.getId(), 10, -1, 0))), today));
        assertThrows(IllegalArgumentException.class, () -> reports.submit(
                new ReportInput(today, null, null, List.of(new LineInput(muffin.getId(), null, null, null))), today));
    }
}
