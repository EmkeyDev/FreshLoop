package com.freshloop.service.excel;

import com.freshloop.model.Weather;
import com.freshloop.service.settings.Currency;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Делает Excel-файлы формата FreshLoop: шаблон по настройкам кафе и файл с тестовыми данными. */
@Service
public class ExcelTemplateService {

    /** Все встроенные столбцы по порядку — для файла с тестовыми данными. */
    public static final List<String> ALL_BUILTIN =
            TemplateSettingsService.BUILTIN.stream().map(TemplateSettingsService.Builtin::name).toList();

    /** Шаблон с выбранными столбцами и двумя строками-примерами. */
    public byte[] template(List<String> columns, Currency currency) {
        LocalDate d = LocalDate.now().minusDays(1);
        return write(List.of(
                new SalesRow(d, "Круассан", 42, 38, 4, currency.demoPrice(150), Weather.CLOUD, -3),
                new SalesRow(d, "Сэндвич", 26, 24, 2, currency.demoPrice(250), Weather.CLOUD, -3)), columns);
    }

    /** Строки продаж во всех встроенных столбцах. */
    public byte[] write(List<SalesRow> rows) {
        return write(rows, ALL_BUILTIN);
    }

    public byte[] write(List<SalesRow> rows, List<String> columns) {
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("Продажи");
            CellStyle head = wb.createCellStyle();
            Font bold = wb.createFont();
            bold.setBold(true);
            head.setFont(bold);
            head.setFillForegroundColor(IndexedColors.LIGHT_YELLOW.getIndex());
            head.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            CellStyle custom = wb.createCellStyle();
            custom.cloneStyleFrom(head);
            custom.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            CellStyle date = wb.createCellStyle();
            date.setDataFormat(wb.getCreationHelper().createDataFormat().getFormat("dd.mm.yyyy"));

            Row h = sheet.createRow(0);
            for (int i = 0; i < columns.size(); i++) {
                Cell c = h.createCell(i);
                c.setCellValue(columns.get(i));
                c.setCellStyle(isBuiltin(columns.get(i)) ? head : custom);
                sheet.setColumnWidth(i, Math.max(11, columns.get(i).length() + 4) * 256);
            }
            int r = 1;
            for (SalesRow s : rows) {
                Row row = sheet.createRow(r++);
                for (int i = 0; i < columns.size(); i++) fill(row, i, columns.get(i), s, date);
            }
            sheet.createFreezePane(0, 1);
            sheet.setAutoFilter(new CellRangeAddress(0, Math.max(1, r - 1), 0, columns.size() - 1));
            help(wb, head, columns);
            wb.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void fill(Row row, int col, String column, SalesRow s, CellStyle date) {
        switch (column.toLowerCase(Locale.ROOT)) {
            case "дата" -> {
                Cell c = row.createCell(col);
                c.setCellValue(s.date());
                c.setCellStyle(date);
            }
            case "товар" -> row.createCell(col).setCellValue(s.product());
            case "испечено" -> num(row, col, s.baked());
            case "продано" -> num(row, col, s.sold());
            case "списано" -> num(row, col, s.wasted());
            case "цена" -> num(row, col, s.price());
            case "погода" -> { if (s.weather() != null) row.createCell(col).setCellValue(s.weather().label()); }
            case "температура" -> num(row, col, s.temperature());
            default -> { } // свой столбец кафе — оставляем пустым
        }
    }

    private static void help(Workbook wb, CellStyle head, List<String> columns) {
        List<String> lines = new ArrayList<>(List.of(
                "Как заполнять шаблон FreshLoop",
                "",
                "Одна строка = один товар за один день.",
                "Обязательные столбцы: Дата, Товар, Продано.",
                ""));
        for (TemplateSettingsService.Builtin b : TemplateSettingsService.BUILTIN) {
            if (columns.stream().anyMatch(c -> c.equalsIgnoreCase(b.name()))) lines.add(b.name() + " — " + b.hint() + ".");
        }
        List<String> own = columns.stream().filter(c -> !isBuiltin(c)).toList();
        if (!own.isEmpty()) {
            lines.add("");
            lines.add("Ваши столбцы (серые): " + String.join(", ", own) + ". FreshLoop их не читает — они для ваших заметок.");
        }
        lines.add("");
        lines.add("Дата — в формате 31.12.2026 или как дата Excel. Порядок столбцов может быть любым.");
        lines.add("Повторная загрузка того же дня не создаёт дублей: строка за этот день и товар перезаписывается.");

        Sheet sheet = wb.createSheet("Инструкция");
        for (int i = 0; i < lines.size(); i++) sheet.createRow(i).createCell(0).setCellValue(lines.get(i));
        sheet.getRow(0).getCell(0).setCellStyle(head);
        sheet.setColumnWidth(0, 110 * 256);
    }

    private static boolean isBuiltin(String column) {
        return ALL_BUILTIN.stream().anyMatch(b -> b.equalsIgnoreCase(column));
    }

    private static void num(Row row, int col, Integer v) {
        if (v != null) row.createCell(col).setCellValue(v);
    }
}
