package com.freshloop.service.settings;

import com.freshloop.model.Product;
import com.freshloop.repository.DailySaleRepository;
import com.freshloop.repository.ProductRepository;
import com.freshloop.service.settings.SettingsService.SettingsInput;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class SettingsServiceTest {

    @Autowired SettingsService settings;
    @Autowired ProductRepository products;
    @Autowired DailySaleRepository sales;
    @Autowired Clock clock;

    @BeforeEach
    void clean() {
        sales.deleteAll();
        products.deleteAll();
    }

    @AfterEach
    void restore() {
        settings.save(new SettingsInput("Сдоба", "bishkek", "KGS", true, null));
    }

    @Test
    void newCafeStartsInBishkekWithSom() {
        var v = settings.view();
        assertEquals("KG", v.country());
        assertEquals("Бишкек", v.cityName());
        assertEquals("сом", v.currencySymbol());
        assertEquals(ZoneId.of("Asia/Bishkek"), clock.getZone());
    }

    @Test
    void changingCityChangesZoneAndHolidays() {
        settings.save(new SettingsInput(null, "tashkent", null, null, null));
        assertEquals(ZoneId.of("Asia/Tashkent"), clock.getZone());
        assertEquals(Region.Country.UZ, settings.current().country());
        assertTrue(Region.Country.KG.isHoliday(LocalDate.of(2026, 8, 31)));   // День независимости КР
        assertFalse(Region.Country.KZ.isHoliday(LocalDate.of(2026, 8, 31)));
    }

    @Test
    void currencyChangeCanConvertPrices() {
        Product p = products.save(new Product("Круассан", 150));
        settings.save(new SettingsInput(null, null, "KZT", null, 6.0));
        assertEquals(900, products.findById(p.getId()).orElseThrow().getPrice());
        assertEquals("₸", settings.view().currencySymbol());

        settings.save(new SettingsInput(null, null, "KGS", null, null)); // без курса цены не трогаем
        assertEquals(900, products.findById(p.getId()).orElseThrow().getPrice());
    }

    @Test
    void rejectsBadInput() {
        assertThrows(IllegalArgumentException.class, () -> settings.save(new SettingsInput(" ", null, null, null, null)));
        assertThrows(IllegalArgumentException.class, () -> settings.save(new SettingsInput(null, "paris", null, null, null)));
        assertThrows(IllegalArgumentException.class, () -> settings.save(new SettingsInput(null, null, "EUR", null, null)));
        assertThrows(IllegalArgumentException.class, () -> settings.save(new SettingsInput(null, null, "KZT", null, -2.0)));
    }

    @Test
    void demoPricesAreRound() {
        assertEquals(150, Currency.KGS.demoPrice(150));
        assertEquals(900, Currency.KZT.demoPrice(150));
        assertEquals(22000, Currency.UZS.demoPrice(150));
    }
}
