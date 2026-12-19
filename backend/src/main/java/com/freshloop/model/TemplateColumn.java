package com.freshloop.model;

import jakarta.persistence.*;

/**
 * Столбец шаблона Excel, который кафе настроило под себя.
 * Встроенные столбцы (Дата, Товар, Продано…) нельзя удалить, только выключить необязательные.
 * Свои столбцы кафе добавляет и удаляет само; FreshLoop их при загрузке не читает.
 */
@Entity
@Table(name = "template_columns")
public class TemplateColumn {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 40)
    private String name;

    private boolean builtin;
    private boolean required;
    private boolean enabled = true;
    private int position;

    protected TemplateColumn() {
    }

    public TemplateColumn(String name, boolean builtin, boolean required, boolean enabled, int position) {
        this.name = name;
        this.builtin = builtin;
        this.required = required;
        this.enabled = enabled;
        this.position = position;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public boolean isBuiltin() { return builtin; }
    public boolean isRequired() { return required; }
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public int getPosition() { return position; }
    public void setPosition(int position) { this.position = position; }
}
