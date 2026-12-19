package com.freshloop.service.settings;

import com.freshloop.model.CafeSettings;
import com.freshloop.model.Product;
import com.freshloop.model.SurpriseBag;
import com.freshloop.repository.CafeSettingsRepository;
import com.freshloop.repository.ProductRepository;
import com.freshloop.repository.SurpriseBagRepository;
import com.freshloop.service.settings.Region.City;
import com.freshloop.service.settings.Region.Country;
import org.springframework.boot.context.event.ApplicationStartedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;

/** Настройки кафе: название, регион, валюта, автоматическая погода. */
@Service
public class SettingsService {

    /** Текущие настройки в памяти — их читают прогноз, погода и шаблоны на каждый запрос. */
    public record Current(String cafeName, City city, Currency currency, boolean autoWeather) {
        public Country country() { return city.country(); }
    }

    public record SettingsView(String cafeName, String country, String countryName, String city, String cityName,
                               String zone, String currency, String currencySymbol, String currencyName,
                               boolean autoWeather, int bagValueHint, int bagPriceHint) {
    }

    /** convertRate — если задан, цены товаров и активных пакетов умножаются на него (смена валюты). */
    public record SettingsInput(String cafeName, String city, String currency, Boolean autoWeather, Double convertRate) {
    }

    public record CityOption(String id, String name) {
    }

    public record CountryOption(String code, String name, String currency, List<CityOption> cities) {
    }

    /** approxPerSom — примерный курс для подсказки при смене валюты; настоящий курс кафе вводит само. */
    public record CurrencyOption(String code, String name, String symbol, double approxPerSom) {
    }

    public record Options(List<CountryOption> countries, List<CurrencyOption> currencies) {
    }

    private final CafeSettingsRepository repo;
    private final ProductRepository products;
    private final SurpriseBagRepository bags;
    private final CafeClock clock;
    private volatile Current current;

    public SettingsService(CafeSettingsRepository repo, ProductRepository products, SurpriseBagRepository bags, CafeClock clock) {
        this.repo = repo;
        this.products = products;
        this.bags = bags;
        this.clock = clock;
    }

    /** До демо-данных и первых запросов: создаём настройки и выставляем часовой пояс. */
    @EventListener(ApplicationStartedEvent.class)
    @Transactional
    public void init() {
        apply(load());
    }

    public Current current() {
        Current c = current;
        if (c == null) {
            synchronized (this) {
                if (current == null) apply(load());
                c = current;
            }
        }
        return c;
    }

    public SettingsView view() {
        return view(current());
    }

    @Transactional
    public SettingsView save(SettingsInput in) {
        CafeSettings s = load();
        if (in.cafeName() != null) {
            String name = in.cafeName().trim().replaceAll("\\s+", " ");
            if (name.isEmpty()) throw new IllegalArgumentException("Укажите название кафе");
            if (name.length() > 60) throw new IllegalArgumentException("Название кафе слишком длинное");
            s.setCafeName(name);
        }
        if (in.city() != null) {
            Region.city(in.city()).orElseThrow(() -> new IllegalArgumentException("Неизвестный город"));
            s.setCity(in.city());
        }
        if (in.currency() != null) s.setCurrency(currency(in.currency()).name());
        if (in.autoWeather() != null) s.setAutoWeather(in.autoWeather());
        if (in.convertRate() != null) convert(in.convertRate());
        return view(apply(repo.save(s)));
    }

    public Options options() {
        List<CountryOption> countries = Arrays.stream(Country.values())
                .map(c -> new CountryOption(c.name(), c.title(), c.currency().name(),
                        Region.CITIES.stream().filter(x -> x.country() == c).map(x -> new CityOption(x.id(), x.name())).toList()))
                .toList();
        List<CurrencyOption> currencies = Arrays.stream(Currency.values())
                .map(c -> new CurrencyOption(c.name(), c.title(), c.symbol(), c.perSom())).toList();
        return new Options(countries, currencies);
    }

    /** Пересчёт цен при смене валюты: товары и пакеты, которые ещё не забрали. */
    private void convert(double rate) {
        if (!(rate > 0) || rate > 100_000) throw new IllegalArgumentException("Курс должен быть положительным числом");
        for (Product p : products.findAll()) {
            if (p.getPrice() != null) p.setPrice((int) Math.max(1, Math.round(p.getPrice() * rate)));
        }
        LocalDate today = LocalDate.now(clock);
        for (SurpriseBag b : bags.findByPickupDateGreaterThanEqualOrderByCreatedAtDesc(today)) {
            b.setFoodValue((int) Math.max(1, Math.round(b.getFoodValue() * rate)));
            b.setPrice((int) Math.max(1, Math.round(b.getPrice() * rate)));
        }
    }

    private CafeSettings load() {
        return repo.findById(CafeSettings.ID).orElseGet(() -> {
            // В базе уже есть товары, а настроек нет — это данные из прошлой версии, где всё было в тенге.
            boolean legacy = products.count() > 0;
            return repo.save(legacy
                    ? new CafeSettings("Сдоба", "almaty", Currency.KZT.name())
                    : new CafeSettings("Сдоба", "bishkek", Currency.KGS.name()));
        });
    }

    private Current apply(CafeSettings s) {
        City city = Region.city(s.getCity()).orElseGet(() -> Region.city("bishkek").orElseThrow());
        Current c = new Current(s.getCafeName(), city, currency(s.getCurrency()), s.isAutoWeather());
        clock.setZone(ZoneId.of(city.zone()));
        current = c;
        return c;
    }

    private static SettingsView view(Current c) {
        return new SettingsView(c.cafeName(), c.country().name(), c.country().title(), c.city().id(), c.city().name(),
                c.city().zone(), c.currency().name(), c.currency().symbol(), c.currency().title(), c.autoWeather(),
                c.currency().demoPrice(500), c.currency().demoPrice(170));
    }

    private static Currency currency(String code) {
        try {
            return Currency.valueOf(code.trim().toUpperCase());
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new IllegalArgumentException("Неизвестная валюта");
        }
    }
}
