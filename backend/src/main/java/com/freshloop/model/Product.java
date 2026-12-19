package com.freshloop.model;

import jakarta.persistence.*;

/** Товар кафе: круассан, сэндвич и т. п. */
@Entity
@Table(name = "products")
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 120)
    private String name;

    /** Цена продажи за штуку, в валюте кафе. */
    private Integer price;

    /** Сколько кафе печёт «на глаз», без прогноза. Для сравнения с советом модели. */
    private Integer usualBake;

    protected Product() {
    }

    public Product(String name, Integer price) {
        this.name = name;
        this.price = price;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public Integer getPrice() { return price; }
    public void setPrice(Integer price) { this.price = price; }
    public Integer getUsualBake() { return usualBake; }
    public void setUsualBake(Integer usualBake) { this.usualBake = usualBake; }
}
