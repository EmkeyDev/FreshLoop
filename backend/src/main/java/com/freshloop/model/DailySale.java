package com.freshloop.model;

import jakarta.persistence.*;

import java.time.LocalDate;

/** Итог одного дня по одному товару. Одна строка на пару (дата, товар), поэтому повторный импорт не создаёт дублей. */
@Entity
@Table(name = "daily_sales", uniqueConstraints = @UniqueConstraint(columnNames = {"sale_date", "product_id"}))
public class DailySale {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sale_date", nullable = false)
    private LocalDate date;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "product_id")
    private Product product;

    /** Испечено, шт. Касса этого не знает, поэтому поле необязательное. */
    private Integer baked;

    /** Продано, шт. */
    @Column(nullable = false)
    private int sold;

    /** Списано (выброшено), шт. */
    private Integer wasted;

    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private Weather weather;

    /** Температура, °C. */
    private Integer temperature;

    protected DailySale() {
    }

    public DailySale(LocalDate date, Product product) {
        this.date = date;
        this.product = product;
    }

    public Long getId() { return id; }
    public LocalDate getDate() { return date; }
    public Product getProduct() { return product; }
    public Integer getBaked() { return baked; }
    public void setBaked(Integer baked) { this.baked = baked; }
    public int getSold() { return sold; }
    public void setSold(int sold) { this.sold = sold; }
    public Integer getWasted() { return wasted; }
    public void setWasted(Integer wasted) { this.wasted = wasted; }
    public Weather getWeather() { return weather; }
    public void setWeather(Weather weather) { this.weather = weather; }
    public Integer getTemperature() { return temperature; }
    public void setTemperature(Integer temperature) { this.temperature = temperature; }

    /** Остаток в конце дня: из «списано», а если его нет — «испечено − продано». */
    public int leftover() {
        if (wasted != null) return wasted;
        if (baked != null) return Math.max(0, baked - sold);
        return 0;
    }
}
