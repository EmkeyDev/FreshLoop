package com.freshloop.service.excel;

import com.freshloop.service.settings.Currency;
import com.freshloop.service.settings.Region.Country;
import com.freshloop.repository.TemplateColumnRepository;
import com.freshloop.service.excel.TemplateSettingsService.ColumnInput;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class TemplateSettingsServiceTest {

    @Autowired TemplateSettingsService settings;
    @Autowired ExcelTemplateService templates;
    @Autowired TemplateColumnRepository repo;

    @BeforeEach
    void clean() {
        repo.deleteAll();
    }

    @Test
    void startsWithAllBuiltinColumns() {
        assertEquals(8, settings.list().size());
        assertTrue(settings.list().stream().allMatch(TemplateSettingsService.ColumnView::enabled));
    }

    @Test
    void canTurnOffOptionalAddCustomAndItGoesToTemplate() throws Exception {
        List<ColumnInput> cols = new ArrayList<>();
        settings.list().forEach(c -> cols.add(new ColumnInput(c.name(), !c.name().equals("Погода"))));
        cols.add(2, new ColumnInput("Смена", true));
        settings.save(cols);

        assertEquals(List.of("Дата", "Товар", "Смена", "Продано", "Испечено", "Списано", "Цена", "Температура"), settings.enabledNames());

        byte[] xlsx = templates.template(settings.enabledNames(), Currency.KGS);
        try (var wb = new XSSFWorkbook(new ByteArrayInputStream(xlsx))) {
            Row head = wb.getSheetAt(0).getRow(0);
            assertEquals("Смена", head.getCell(2).getStringCellValue());
            assertEquals(8, head.getLastCellNum());
        }

        // Удаляем свой столбец — он пропадает
        cols.remove(2);
        settings.save(cols);
        assertFalse(settings.enabledNames().contains("Смена"));
    }

    @Test
    void protectsRequiredAndBuiltinColumns() {
        List<ColumnInput> noSold = settings.list().stream().map(c -> new ColumnInput(c.name(), !c.name().equals("Продано"))).toList();
        assertThrows(IllegalArgumentException.class, () -> settings.save(noSold));

        List<ColumnInput> withoutPrice = settings.list().stream().filter(c -> !c.name().equals("Цена")).map(c -> new ColumnInput(c.name(), true)).toList();
        assertThrows(IllegalArgumentException.class, () -> settings.save(withoutPrice));
    }

    @Test
    void rejectsCustomNameThatImportWouldMisread() {
        List<ColumnInput> cols = new ArrayList<>(settings.list().stream().map(c -> new ColumnInput(c.name(), c.enabled())).toList());
        cols.add(new ColumnInput("Цена закупки", true));
        var e = assertThrows(IllegalArgumentException.class, () -> settings.save(cols));
        assertTrue(e.getMessage().contains("«Цена»"), e.getMessage());
    }
}
