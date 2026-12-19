package com.freshloop.service.shift;

import com.freshloop.model.DailySale;
import com.freshloop.model.Product;
import com.freshloop.model.Weather;
import com.freshloop.repository.DailySaleRepository;
import com.freshloop.repository.ProductRepository;
import com.freshloop.service.forecast.ForecastService;
import com.freshloop.service.settings.SettingsService;
import com.freshloop.service.weather.WeatherService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;

/**
 * Отчёт за смену: в конце дня кафе вводит по каждому товару, сколько испекло, продало и сколько осталось.
 * Хранится в тех же строках DailySale, что и импорт из Excel, — повторная отправка за тот же день перезаписывает.
 */
@Service
public class ShiftReportService {

    /** Строка формы: что уже сохранено за день и что советовала модель. */
    public record Line(long productId, String product, Integer price, Integer usualBake, Integer advised,
                       Integer baked, Integer sold, Integer wasted) {
    }

    /** weatherSource: report — из отправленного отчёта, auto — из сервиса погоды, null — неизвестна. */
    public record Report(LocalDate date, boolean submitted, Weather weather, Integer temperature, String weatherSource,
                         String city, List<Line> lines) {
    }

    public record LineInput(long productId, Integer baked, Integer sold, Integer wasted) {
    }

    public record ReportInput(LocalDate date, Weather weather, Integer temperature, List<LineInput> lines) {
    }

    /** Итог после отправки: сколько осталось — чтобы сразу предложить сюрприз-пакет. */
    public record Result(LocalDate date, int products, int sold, int leftover, long leftoverValue, List<String> leftoverItems) {
    }

    private final ProductRepository products;
    private final DailySaleRepository sales;
    private final ForecastService forecast;
    private final WeatherService weatherService;
    private final SettingsService settings;

    public ShiftReportService(ProductRepository products, DailySaleRepository sales, ForecastService forecast,
                              WeatherService weatherService, SettingsService settings) {
        this.products = products;
        this.sales = sales;
        this.forecast = forecast;
        this.weatherService = weatherService;
        this.settings = settings;
    }

    @Transactional(readOnly = true)
    public Report get(LocalDate date) {
        Map<Long, Integer> advised = new HashMap<>();
        try {
            forecast.forecast(date, null, null, null, 0.6).items().forEach(i -> advised.put(i.productId(), i.recommended()));
        } catch (RuntimeException noData) {
            // Истории ещё нет — форма работает и без подсказок модели
        }

        List<Line> lines = new ArrayList<>();
        Weather weather = null;
        Integer temperature = null;
        boolean submitted = false;
        for (Product p : products.findAll(org.springframework.data.domain.Sort.by("id"))) {
            Optional<DailySale> s = sales.findByDateAndProduct(date, p);
            if (s.isPresent()) {
                submitted = true;
                if (weather == null) weather = s.get().getWeather();
                if (temperature == null) temperature = s.get().getTemperature();
            }
            lines.add(new Line(p.getId(), p.getName(), p.getPrice(), p.getUsualBake(), advised.get(p.getId()),
                    s.map(DailySale::getBaked).orElse(null),
                    s.map(DailySale::getSold).orElse(null),
                    s.map(DailySale::getWasted).orElse(null)));
        }
        String source = weather != null || temperature != null ? "report" : null;
        if (source == null) {
            var auto = weatherService.forDate(date);
            if (auto.isPresent()) {
                weather = auto.get().weather();
                temperature = auto.get().temperature();
                source = "auto";
            }
        }
        return new Report(date, submitted, weather, temperature, source, settings.current().city().name(), lines);
    }

    @Transactional
    public Result submit(ReportInput in, LocalDate today) {
        if (in.date() == null) throw new IllegalArgumentException("Не указана дата смены");
        if (in.date().isAfter(today)) throw new IllegalArgumentException("Нельзя отправить отчёт за будущий день");
        if (in.lines() == null || in.lines().isEmpty()) throw new IllegalArgumentException("В отчёте нет товаров");

        Weather weather = in.weather();
        Integer temperature = in.temperature();
        if (weather == null && temperature == null) {
            var auto = weatherService.forDate(in.date());
            if (auto.isPresent()) {
                weather = auto.get().weather();
                temperature = auto.get().temperature();
            }
        }
        int count = 0, soldTotal = 0, leftTotal = 0;
        long leftValue = 0;
        List<String> leftItems = new ArrayList<>();
        for (LineInput l : in.lines()) {
            // Пустая строка — товар в эту смену не готовили, пропускаем
            if (l.sold() == null && l.baked() == null && l.wasted() == null) continue;
            Product p = products.findById(l.productId()).orElseThrow(() -> new NoSuchElementException("Товар не найден"));
            String name = p.getName();
            if (l.sold() == null) throw new IllegalArgumentException(name + ": укажите, сколько продано");
            nonNegative(name, l.baked(), l.sold(), l.wasted());
            Integer wasted = l.wasted() != null ? l.wasted() : l.baked() != null ? Math.max(0, l.baked() - l.sold()) : null;

            DailySale sale = sales.findByDateAndProduct(in.date(), p).orElseGet(() -> new DailySale(in.date(), p));
            sale.setBaked(l.baked());
            sale.setSold(l.sold());
            sale.setWasted(wasted);
            sale.setWeather(weather);
            sale.setTemperature(temperature);
            sales.save(sale);

            count++;
            soldTotal += l.sold();
            int left = wasted == null ? 0 : wasted;
            leftTotal += left;
            if (left > 0) {
                leftItems.add(name.toLowerCase(Locale.ROOT) + " × " + left);
                if (p.getPrice() != null) leftValue += (long) left * p.getPrice();
            }
        }
        if (count == 0) throw new IllegalArgumentException("Заполните хотя бы один товар");
        return new Result(in.date(), count, soldTotal, leftTotal, leftValue, leftItems);
    }

    private static void nonNegative(String name, Integer... values) {
        for (Integer v : values) {
            if (v != null && v < 0) throw new IllegalArgumentException(name + ": числа не могут быть отрицательными");
            if (v != null && v > 10_000) throw new IllegalArgumentException(name + ": слишком большое число — проверьте");
        }
    }
}
