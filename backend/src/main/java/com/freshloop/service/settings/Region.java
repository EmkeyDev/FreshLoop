package com.freshloop.service.settings;

import java.time.LocalDate;
import java.time.MonthDay;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** Страны и города, где работает FreshLoop: часовой пояс, координаты для погоды и праздники. */
public final class Region {

    /**
     * Страна: валюта по умолчанию и праздничные выходные с фиксированной датой.
     * Орозо айт и Курман айт каждый год в разные даты — их пока можно отметить вручную на странице прогноза.
     */
    public enum Country {
        KG("Кыргызстан", Currency.KGS, Set.of(
                MonthDay.of(1, 1), MonthDay.of(1, 7), MonthDay.of(2, 23), MonthDay.of(3, 8), MonthDay.of(3, 21),
                MonthDay.of(4, 7), MonthDay.of(5, 1), MonthDay.of(5, 5), MonthDay.of(5, 9), MonthDay.of(8, 31),
                MonthDay.of(11, 7), MonthDay.of(11, 8))),
        KZ("Казахстан", Currency.KZT, Set.of(
                MonthDay.of(1, 1), MonthDay.of(1, 2), MonthDay.of(1, 7),
                MonthDay.of(3, 8), MonthDay.of(3, 21), MonthDay.of(3, 22), MonthDay.of(3, 23),
                MonthDay.of(5, 1), MonthDay.of(5, 7), MonthDay.of(5, 9),
                MonthDay.of(7, 6), MonthDay.of(8, 30), MonthDay.of(10, 25),
                MonthDay.of(12, 16), MonthDay.of(12, 17))),
        UZ("Узбекистан", Currency.UZS, Set.of(
                MonthDay.of(1, 1), MonthDay.of(3, 8), MonthDay.of(3, 21), MonthDay.of(5, 9),
                MonthDay.of(9, 1), MonthDay.of(10, 1), MonthDay.of(12, 8)));

        private final String title;
        private final Currency currency;
        private final Set<MonthDay> holidays;

        Country(String title, Currency currency, Set<MonthDay> holidays) {
            this.title = title;
            this.currency = currency;
            this.holidays = holidays;
        }

        public String title() { return title; }
        public Currency currency() { return currency; }

        public boolean isHoliday(LocalDate date) {
            return holidays.contains(MonthDay.from(date));
        }
    }

    public record City(String id, String name, Country country, double latitude, double longitude, String zone) {
    }

    public static final List<City> CITIES = List.of(
            new City("bishkek", "Бишкек", Country.KG, 42.875, 74.590, "Asia/Bishkek"),
            new City("osh", "Ош", Country.KG, 40.530, 72.800, "Asia/Bishkek"),
            new City("jalal-abad", "Джалал-Абад", Country.KG, 40.933, 73.000, "Asia/Bishkek"),
            new City("karakol", "Каракол", Country.KG, 42.490, 78.393, "Asia/Bishkek"),
            new City("cholpon-ata", "Чолпон-Ата", Country.KG, 42.650, 77.083, "Asia/Bishkek"),
            new City("tokmok", "Токмок", Country.KG, 42.842, 75.300, "Asia/Bishkek"),
            new City("naryn", "Нарын", Country.KG, 41.428, 75.991, "Asia/Bishkek"),
            new City("talas", "Талас", Country.KG, 42.522, 72.243, "Asia/Bishkek"),
            new City("batken", "Баткен", Country.KG, 40.062, 70.819, "Asia/Bishkek"),
            new City("almaty", "Алматы", Country.KZ, 43.238, 76.889, "Asia/Almaty"),
            new City("astana", "Астана", Country.KZ, 51.169, 71.449, "Asia/Almaty"),
            new City("shymkent", "Шымкент", Country.KZ, 42.317, 69.596, "Asia/Almaty"),
            new City("karaganda", "Караганда", Country.KZ, 49.806, 73.085, "Asia/Almaty"),
            new City("tashkent", "Ташкент", Country.UZ, 41.311, 69.280, "Asia/Tashkent"),
            new City("samarkand", "Самарканд", Country.UZ, 39.654, 66.976, "Asia/Samarkand"),
            new City("fergana", "Фергана", Country.UZ, 40.384, 71.786, "Asia/Tashkent"));

    private Region() {
    }

    public static Optional<City> city(String id) {
        return CITIES.stream().filter(c -> c.id().equals(id)).findFirst();
    }
}
