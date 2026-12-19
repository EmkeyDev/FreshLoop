package com.freshloop.model;

import jakarta.persistence.*;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

/** Сюрприз-пакет с остатками, который кафе выставляет вечером со скидкой. */
@Entity
@Table(name = "surprise_bags")
public class SurpriseBag {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String cafeName;

    @Column(length = 200)
    private String contents;

    /** Стоимость еды внутри по меню, в валюте кафе. */
    private int foodValue;

    /** Цена пакета для покупателя, в валюте кафе. */
    private int price;

    /** Сколько пакетов выставлено. */
    private int quantity;

    private LocalDate pickupDate;
    private LocalTime pickupFrom;

    private Instant createdAt = Instant.now();

    protected SurpriseBag() {
    }

    public SurpriseBag(String cafeName, String contents, int foodValue, int price, int quantity,
                       LocalDate pickupDate, LocalTime pickupFrom) {
        this.cafeName = cafeName;
        this.contents = contents;
        this.foodValue = foodValue;
        this.price = price;
        this.quantity = quantity;
        this.pickupDate = pickupDate;
        this.pickupFrom = pickupFrom;
    }

    public Long getId() { return id; }
    public String getCafeName() { return cafeName; }
    public String getContents() { return contents; }
    public int getFoodValue() { return foodValue; }
    public void setFoodValue(int foodValue) { this.foodValue = foodValue; }
    public int getPrice() { return price; }
    public void setPrice(int price) { this.price = price; }
    public int getQuantity() { return quantity; }
    public LocalDate getPickupDate() { return pickupDate; }
    public LocalTime getPickupFrom() { return pickupFrom; }
    public Instant getCreatedAt() { return createdAt; }
}
