package com.freshloop.service.excel;

import com.freshloop.model.TemplateColumn;
import com.freshloop.repository.TemplateColumnRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

/** Какие столбцы попадают в шаблон Excel: встроенные можно выключать, свои — добавлять и удалять. */
@Service
public class TemplateSettingsService {

    /** Встроенный столбец: FreshLoop умеет его читать при импорте. */
    public record Builtin(String name, boolean required, String hint) {
    }

    public static final List<Builtin> BUILTIN = List.of(
            new Builtin("Дата", true, "день продаж"),
            new Builtin("Товар", true, "название товара"),
            new Builtin("Продано", true, "штук за день"),
            new Builtin("Испечено", false, "нужно, чтобы считать экономию"),
            new Builtin("Списано", false, "сколько выбросили"),
            new Builtin("Цена", false, "цена за штуку"),
            new Builtin("Погода", false, "солнце, облачно, дождь"),
            new Builtin("Температура", false, "°C"));

    private static final int MAX_COLUMNS = 20;

    public record ColumnView(String name, boolean builtin, boolean required, boolean enabled, String hint) {
    }

    /** Что присылает фронтенд: полный список в нужном порядке. */
    public record ColumnInput(String name, boolean enabled) {
    }

    private final TemplateColumnRepository columns;

    public TemplateSettingsService(TemplateColumnRepository columns) {
        this.columns = columns;
    }

    @Transactional
    public List<ColumnView> list() {
        return stored().stream().map(TemplateSettingsService::view).toList();
    }

    /** Названия включённых столбцов по порядку — для шаблона. */
    @Transactional
    public List<String> enabledNames() {
        return stored().stream().filter(TemplateColumn::isEnabled).map(TemplateColumn::getName).toList();
    }

    /**
     * Сохраняет новый список. Встроенные столбцы должны остаться (их можно только выключить, кроме обязательных),
     * свои — любые, с уникальными названиями.
     */
    @Transactional
    public List<ColumnView> save(List<ColumnInput> input) {
        if (input == null || input.isEmpty()) throw new IllegalArgumentException("Список столбцов пустой");
        if (input.size() > MAX_COLUMNS) throw new IllegalArgumentException("Не больше " + MAX_COLUMNS + " столбцов");

        Map<String, TemplateColumn> existing = new HashMap<>();
        for (TemplateColumn c : stored()) existing.put(key(c.getName()), c);

        Set<String> seen = new HashSet<>();
        List<TemplateColumn> result = new ArrayList<>();
        for (int i = 0; i < input.size(); i++) {
            ColumnInput in = input.get(i);
            String name = in.name() == null ? "" : in.name().trim().replaceAll("\\s+", " ");
            if (name.isEmpty()) throw new IllegalArgumentException("У столбца нет названия");
            if (name.length() > 40) throw new IllegalArgumentException("Слишком длинное название: «" + name + "»");
            if (!seen.add(key(name))) throw new IllegalArgumentException("Столбец «" + name + "» указан дважды");

            Optional<Builtin> b = builtin(name);
            if (b.isEmpty()) {
                // Свой столбец не должен совпадать с тем, что импорт читает как встроенный
                Optional<String> clash = ExcelImportService.recognizedAs(name);
                if (clash.isPresent()) {
                    throw new IllegalArgumentException("Название «" + name + "» FreshLoop прочитает как «" + clash.get()
                            + "». Назовите столбец иначе, например «Заметка: " + name.toLowerCase(Locale.ROOT) + "»");
                }
            }
            TemplateColumn c = existing.remove(key(name));
            if (c == null) c = new TemplateColumn(b.map(Builtin::name).orElse(name), b.isPresent(), b.map(Builtin::required).orElse(false), true, i);
            if (c.isRequired() && !in.enabled()) throw new IllegalArgumentException("Столбец «" + c.getName() + "» обязательный, его нельзя выключить");
            c.setEnabled(in.enabled());
            c.setPosition(i);
            result.add(c);
        }
        for (TemplateColumn left : existing.values()) {
            if (left.isBuiltin()) throw new IllegalArgumentException("Встроенный столбец «" + left.getName() + "» нельзя удалить — только выключить");
            columns.delete(left);
        }
        columns.flush();
        return columns.saveAll(result).stream().map(TemplateSettingsService::view).toList();
    }

    /** Возвращает настройки к исходным: только встроенные столбцы, все включены. */
    @Transactional
    public List<ColumnView> reset() {
        columns.deleteAllInBatch();
        return list();
    }

    private List<TemplateColumn> stored() {
        List<TemplateColumn> all = columns.findAllByOrderByPositionAsc();
        if (!all.isEmpty()) return all;
        List<TemplateColumn> seed = new ArrayList<>();
        for (int i = 0; i < BUILTIN.size(); i++) {
            Builtin b = BUILTIN.get(i);
            seed.add(new TemplateColumn(b.name(), true, b.required(), true, i));
        }
        return columns.saveAll(seed);
    }

    private static Optional<Builtin> builtin(String name) {
        return BUILTIN.stream().filter(b -> key(b.name()).equals(key(name))).findFirst();
    }

    private static ColumnView view(TemplateColumn c) {
        String hint = builtin(c.getName()).map(Builtin::hint).orElse("свой столбец — FreshLoop его не читает");
        return new ColumnView(c.getName(), c.isBuiltin(), c.isRequired(), c.isEnabled(), hint);
    }

    private static String key(String s) {
        return s.trim().toLowerCase(Locale.ROOT).replace('ё', 'е');
    }
}
