package com.freshloop.demo;

import com.freshloop.model.Weather;
import com.freshloop.service.excel.SalesRow;
import com.freshloop.service.settings.Currency;
import com.freshloop.service.settings.Region.Country;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Тестовая история продаж выдуманного кафе. Кафе печёт «на глаз» одно и то же количество,
 * поэтому в данных есть и остатки, и дни, когда товара не хватило. Данные детерминированы (фиксированное зерно).
 */
public final class SampleDataGenerator {

    /** Товар: цена в сомах, сколько печёт кафе, базовый спрос, реакция на дождь, праздник и тепло. */
    public record SampleProduct(String name, int price, int usualBake, double base, double rain,
                                double holiday, double perDegree, double[] weekday) {
    }

    private static final double[] WEEK = {0.8, 0.9, 0.95, 1.0, 1.1, 1.3, 1.25}; // пн..вс
    private static final double[] OFFICE = {1.1, 1.1, 1.1, 1.1, 1.05, 0.7, 0.6};

    public static final List<SampleProduct> PRODUCTS = List.of(
            new SampleProduct("Круассан", 150, 42, 33, 1.15, 1.4, -0.006, WEEK),
            new SampleProduct("Булочка с корицей", 120, 33, 25, 1.25, 1.3, -0.007, WEEK),
            new SampleProduct("Сэндвич", 250, 26, 21, 0.85, 0.7, 0.004, OFFICE),
            new SampleProduct("Маффин", 130, 16, 10, 1.1, 1.5, -0.004, WEEK));

    private SampleDataGenerator() {
    }

    public static Map<String, Integer> usualBakes() {
        return PRODUCTS.stream().collect(java.util.stream.Collectors.toMap(SampleProduct::name, SampleProduct::usualBake));
    }

    /** История за {@code days} дней, последний день — {@code lastDay}; цены в валюте кафе, праздники страны. */
    public static List<SalesRow> generate(LocalDate lastDay, int days, long seed, Country country, Currency currency) {
        Random rnd = new Random(seed);
        List<SalesRow> rows = new ArrayList<>();
        for (LocalDate d = lastDay.minusDays(days - 1L); !d.isAfter(lastDay); d = d.plusDays(1)) {
            double r = rnd.nextDouble();
            Weather w = r < 0.25 ? Weather.RAIN : r < 0.6 ? Weather.CLOUD : Weather.SUN;
            int temp = (int) Math.round(seasonalTemp(d) + (rnd.nextDouble() - 0.5) * 8);
            boolean holiday = country.isHoliday(d);
            int dow = d.getDayOfWeek().getValue() - 1;
            for (SampleProduct p : PRODUCTS) {
                double weatherK = switch (w) {
                    case RAIN -> p.rain();
                    case CLOUD -> 1 + (p.rain() - 1) / 3;
                    case SUN -> 1;
                };
                double mean = p.base() * p.weekday()[dow] * weatherK * (holiday ? p.holiday() : 1) * (1 + p.perDegree() * temp);
                double noise = 1 + (rnd.nextDouble() + rnd.nextDouble() + rnd.nextDouble() - 1.5) * 0.22;
                int demand = Math.max(0, (int) Math.round(mean * noise));
                int baked = p.usualBake();
                int sold = Math.min(demand, baked);
                rows.add(new SalesRow(d, p.name(), baked, sold, baked - sold, currency.demoPrice(p.price()), w, temp));
            }
        }
        return rows;
    }

    /** Грубая сезонная температура для Алматы/Астаны: около −5 °C зимой и +25 °C летом. */
    static double seasonalTemp(LocalDate d) {
        return 10 + 15 * Math.sin(2 * Math.PI * (d.getDayOfYear() - 110) / 365.0);
    }
}
