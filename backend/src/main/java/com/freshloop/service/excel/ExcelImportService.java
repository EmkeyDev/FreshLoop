package com.freshloop.service.excel;

import com.freshloop.model.DailySale;
import com.freshloop.model.Product;
import com.freshloop.model.Weather;
import com.freshloop.repository.DailySaleRepository;
import com.freshloop.repository.ProductRepository;
import org.apache.poi.ss.usermodel.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;

/**
 * Загрузка продаж из Excel (.xlsx, .xls) или CSV.
 * Столбцы ищутся по названиям в строке заголовка (в первых 15 строках), порядок не важен.
 * Строки с одинаковыми датой и товаром внутри файла суммируются (подходит для выгрузок по чекам),
 * а в базе перезаписывают прежнее значение — повторная загрузка не удваивает продажи.
 */
@Service
public class ExcelImportService {

    enum Col { DATE, PRODUCT, BAKED, SOLD, WASTED, PRICE, WEATHER, TEMP }

    /** Варианты названий столбцов: шаблон FreshLoop и типичные названия из кассовых отчётов. */
    private static final Map<Col, List<String>> ALIASES = Map.of(
            Col.DATE, List.of("дата", "день", "date"),
            Col.PRODUCT, List.of("товар", "наименование", "номенклатура", "блюдо", "продукт", "позиция", "product", "item"),
            Col.BAKED, List.of("испечено", "произведено", "приготовлено", "выпуск", "baked", "produced"),
            Col.SOLD, List.of("продано", "продажи", "количество", "кол-во", "колво", "sold", "qty", "quantity"),
            Col.WASTED, List.of("списано", "списание", "выброшено", "остаток", "wasted", "waste"),
            Col.PRICE, List.of("цена", "price"),
            Col.WEATHER, List.of("погода", "weather"),
            Col.TEMP, List.of("температура", "темп", "temp"));

    private static final List<DateTimeFormatter> DATE_FORMATS = List.of(
            DateTimeFormatter.ofPattern("d.M.uuuu"), DateTimeFormatter.ofPattern("d.M.uu"),
            DateTimeFormatter.ISO_LOCAL_DATE, DateTimeFormatter.ofPattern("d/M/uuuu"));

    private static final int MAX_ERRORS = 50;

    public record RowError(int row, String message) {
    }

    public record ImportResult(int rowsRead, int saved, int created, int updated, int skipped,
                               List<String> newProducts, LocalDate from, LocalDate to, List<RowError> errors) {
    }

    private final ProductRepository products;
    private final DailySaleRepository sales;

    public ExcelImportService(ProductRepository products, DailySaleRepository sales) {
        this.products = products;
        this.sales = sales;
    }

    @Transactional
    public ImportResult importFile(InputStream in, String filename) throws IOException {
        List<List<String>> table;
        List<List<LocalDate>> dates;
        String name = filename == null ? "" : filename.toLowerCase(Locale.ROOT);
        if (name.endsWith(".csv") || name.endsWith(".txt")) {
            table = readCsv(in);
            dates = null;
        } else {
            Grid g = readWorkbook(in);
            table = g.text;
            dates = g.dates;
        }
        return importTable(table, dates);
    }

    @Transactional
    public ImportResult importRows(List<SalesRow> rows) {
        return save(rows, 0, new ArrayList<>(), rows.size());
    }

    // ---------- чтение файла ----------

    private record Grid(List<List<String>> text, List<List<LocalDate>> dates) {
    }

    private Grid readWorkbook(InputStream in) throws IOException {
        try (Workbook wb = WorkbookFactory.create(in)) {
            Sheet sheet = wb.getSheetAt(0);
            DataFormatter fmt = new DataFormatter(Locale.forLanguageTag("ru"));
            FormulaEvaluator ev = wb.getCreationHelper().createFormulaEvaluator();
            List<List<String>> text = new ArrayList<>();
            List<List<LocalDate>> dates = new ArrayList<>();
            for (int r = 0; r <= sheet.getLastRowNum(); r++) {
                Row row = sheet.getRow(r);
                List<String> t = new ArrayList<>();
                List<LocalDate> d = new ArrayList<>();
                if (row != null) {
                    for (int c = 0; c < Math.max(0, row.getLastCellNum()); c++) {
                        Cell cell = row.getCell(c);
                        if (cell == null) {
                            t.add("");
                            d.add(null);
                            continue;
                        }
                        CellType type = cell.getCellType() == CellType.FORMULA ? ev.evaluateFormulaCell(cell) : cell.getCellType();
                        if (type == CellType.NUMERIC) {
                            double v = cell.getNumericCellValue();
                            // Число без лишнего форматирования: 38, а не «38,00» или «1 500»
                            t.add(v == Math.rint(v) ? String.valueOf((long) v) : String.valueOf(v));
                            d.add(DateUtil.isCellDateFormatted(cell) ? cell.getLocalDateTimeCellValue().toLocalDate()
                                    : DateUtil.isValidExcelDate(v) && v > 30000 && v < 80000 && v == Math.rint(v)
                                    ? DateUtil.getLocalDateTime(v).toLocalDate() : null);
                        } else {
                            t.add(fmt.formatCellValue(cell, ev).trim());
                            d.add(null);
                        }
                    }
                }
                text.add(t);
                dates.add(d);
            }
            return new Grid(text, dates);
        }
    }

    private List<List<String>> readCsv(InputStream in) throws IOException {
        BufferedReader br = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
        List<List<String>> rows = new ArrayList<>();
        String line;
        Character sep = null;
        while ((line = br.readLine()) != null) {
            if (line.startsWith("\uFEFF")) line = line.substring(1);
            if (sep == null && !line.isBlank()) sep = line.chars().filter(ch -> ch == ';').count() >= line.chars().filter(ch -> ch == ',').count() ? ';' : ',';
            rows.add(splitCsv(line, sep == null ? ';' : sep));
        }
        return rows;
    }

    private static List<String> splitCsv(String line, char sep) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (ch == '"') {
                if (quoted && i + 1 < line.length() && line.charAt(i + 1) == '"') { cur.append('"'); i++; }
                else quoted = !quoted;
            } else if (ch == sep && !quoted) {
                out.add(cur.toString().trim());
                cur.setLength(0);
            } else cur.append(ch);
        }
        out.add(cur.toString().trim());
        return out;
    }

    // ---------- разбор таблицы ----------

    private ImportResult importTable(List<List<String>> table, List<List<LocalDate>> dates) {
        int headerRow = -1;
        Map<Col, Integer> cols = null;
        for (int r = 0; r < Math.min(15, table.size()); r++) {
            Map<Col, Integer> found = matchHeader(table.get(r));
            if (found.containsKey(Col.DATE) && found.containsKey(Col.PRODUCT) && found.containsKey(Col.SOLD)) {
                headerRow = r;
                cols = found;
                break;
            }
        }
        if (cols == null) {
            throw new IllegalArgumentException("Не нашли строку заголовка. Нужны столбцы «Дата», «Товар» и «Продано» — скачайте шаблон FreshLoop.");
        }

        List<RowError> errors = new ArrayList<>();
        List<SalesRow> rows = new ArrayList<>();
        int read = 0;
        for (int r = headerRow + 1; r < table.size(); r++) {
            List<String> row = table.get(r);
            if (row.stream().allMatch(String::isBlank)) continue;
            int excelRow = r + 1;
            String product = cell(row, cols.get(Col.PRODUCT));
            String low = product.toLowerCase(Locale.ROOT);
            if (low.startsWith("итого") || low.startsWith("всего")) continue;
            read++;
            try {
                LocalDate date = dates != null ? at(dates.get(r), cols.get(Col.DATE)) : null;
                if (date == null) date = parseDate(cell(row, cols.get(Col.DATE)));
                if (product.isBlank()) throw new IllegalArgumentException("пустое название товара");
                Integer sold = number(cell(row, cols.get(Col.SOLD)), "Продано");
                if (sold == null) throw new IllegalArgumentException("не указано, сколько продано");
                rows.add(new SalesRow(date, product.replaceAll("\\s+", " ").trim(),
                        number(cell(row, cols.get(Col.BAKED)), "Испечено"), sold,
                        number(cell(row, cols.get(Col.WASTED)), "Списано"),
                        number(cell(row, cols.get(Col.PRICE)), "Цена"),
                        Weather.parse(cell(row, cols.get(Col.WEATHER))),
                        number(cell(row, cols.get(Col.TEMP)), "Температура")));
            } catch (IllegalArgumentException e) {
                if (errors.size() < MAX_ERRORS) errors.add(new RowError(excelRow, e.getMessage()));
            }
        }
        return save(rows, read - rows.size(), errors, read);
    }

    private static final Map<Col, String> LABELS = Map.of(
            Col.DATE, "Дата", Col.PRODUCT, "Товар", Col.BAKED, "Испечено", Col.SOLD, "Продано",
            Col.WASTED, "Списано", Col.PRICE, "Цена", Col.WEATHER, "Погода", Col.TEMP, "Температура");

    /** Как импорт поймёт заголовок: «Кол-во» → «Продано». Пусто — столбец не читается. */
    public static Optional<String> recognizedAs(String header) {
        Map<Col, Integer> m = matchHeader(List.of(header));
        return m.keySet().stream().findFirst().map(LABELS::get);
    }

    private static Map<Col, Integer> matchHeader(List<String> row) {
        Map<Col, Integer> found = new EnumMap<>(Col.class);
        for (int c = 0; c < row.size(); c++) {
            String h = row.get(c).toLowerCase(Locale.ROOT).replace('ё', 'е').trim();
            if (h.isEmpty()) continue;
            for (Col col : Col.values()) {
                if (found.containsKey(col)) continue;
                if (ALIASES.get(col).stream().anyMatch(h::startsWith)) {
                    found.put(col, c);
                    break;
                }
            }
        }
        return found;
    }

    private static String cell(List<String> row, Integer c) {
        return c == null || c >= row.size() ? "" : row.get(c).trim();
    }

    private static LocalDate at(List<LocalDate> row, Integer c) {
        return c == null || c >= row.size() ? null : row.get(c);
    }

    static LocalDate parseDate(String s) {
        String v = s.trim();
        if (v.length() > 10 && v.charAt(10) == ' ') v = v.substring(0, 10); // «01.12.2026 00:00»
        for (DateTimeFormatter f : DATE_FORMATS) {
            try {
                return LocalDate.parse(v, f);
            } catch (DateTimeParseException ignored) {
                // пробуем следующий формат
            }
        }
        throw new IllegalArgumentException(v.isEmpty() ? "пустая дата" : "не понимаем дату «" + v + "»");
    }

    static Integer number(String s, String column) {
        String v = s.replace('\u00A0', ' ').replace(" ", "").replace(',', '.').trim()
                .replaceAll("(?iu)(₸|₽|тг|тенге|сом|сум|руб\\.?|kgs|kzt|uzs|rub)$", "");
        if (v.isEmpty() || v.equals("-")) return null;
        try {
            double d = Double.parseDouble(v);
            return (int) Math.round(d);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("в столбце «" + column + "» не число: «" + s + "»");
        }
    }

    // ---------- сохранение ----------

    private ImportResult save(List<SalesRow> rows, int skipped, List<RowError> errors, int read) {
        // Суммируем строки за один день и один товар (несколько чеков, несколько строк кассы)
        Map<String, SalesRow> merged = new LinkedHashMap<>();
        for (SalesRow s : rows) {
            String key = s.date() + "|" + s.product().toLowerCase(Locale.ROOT);
            merged.merge(key, s, (a, b) -> new SalesRow(a.date(), a.product(), sum(a.baked(), b.baked()),
                    a.sold() + b.sold(), sum(a.wasted(), b.wasted()),
                    b.price() != null ? b.price() : a.price(),
                    a.weather() != null ? a.weather() : b.weather(),
                    a.temperature() != null ? a.temperature() : b.temperature()));
        }

        Map<String, Product> cache = new HashMap<>();
        List<String> newProducts = new ArrayList<>();
        int created = 0, updated = 0;
        LocalDate from = null, to = null;
        for (SalesRow s : merged.values()) {
            Product p = cache.computeIfAbsent(s.product().toLowerCase(Locale.ROOT), k ->
                    products.findByNameIgnoreCase(s.product()).orElseGet(() -> {
                        newProducts.add(s.product());
                        return products.save(new Product(s.product(), s.price()));
                    }));
            if (s.price() != null && !s.price().equals(p.getPrice())) p.setPrice(s.price());

            Optional<DailySale> existing = sales.findByDateAndProduct(s.date(), p);
            DailySale sale = existing.orElseGet(() -> new DailySale(s.date(), p));
            if (existing.isPresent()) updated++;
            else created++;
            sale.setSold(s.sold());
            sale.setBaked(s.baked());
            sale.setWasted(s.wasted());
            sale.setWeather(s.weather());
            sale.setTemperature(s.temperature());
            sales.save(sale);

            if (from == null || s.date().isBefore(from)) from = s.date();
            if (to == null || s.date().isAfter(to)) to = s.date();
        }
        return new ImportResult(read, merged.size(), created, updated, skipped, newProducts, from, to, errors);
    }

    private static Integer sum(Integer a, Integer b) {
        if (a == null) return b;
        if (b == null) return a;
        return a + b;
    }
}
