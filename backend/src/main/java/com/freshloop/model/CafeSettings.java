package com.freshloop.model;

import jakarta.persistence.*;

/** Настройки кафе — одна строка: название, город (часовой пояс, погода, праздники), валюта. */
@Entity
@Table(name = "cafe_settings")
public class CafeSettings {

    public static final long ID = 1L;

    @Id
    private Long id = ID;

    @Column(nullable = false, length = 60)
    private String cafeName;

    @Column(nullable = false, length = 40)
    private String city;

    @Column(nullable = false, length = 3)
    private String currency;

    private boolean autoWeather = true;

    protected CafeSettings() {
    }

    public CafeSettings(String cafeName, String city, String currency) {
        this.cafeName = cafeName;
        this.city = city;
        this.currency = currency;
    }

    public String getCafeName() { return cafeName; }
    public void setCafeName(String cafeName) { this.cafeName = cafeName; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public boolean isAutoWeather() { return autoWeather; }
    public void setAutoWeather(boolean autoWeather) { this.autoWeather = autoWeather; }
}
