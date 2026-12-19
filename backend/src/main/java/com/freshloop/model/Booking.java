package com.freshloop.model;

import jakarta.persistence.*;

import java.time.Instant;

/** Бронь покупателя на один сюрприз-пакет. Код показывают на кассе. */
@Entity
@Table(name = "bookings")
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "bag_id")
    private SurpriseBag bag;

    @Column(nullable = false, unique = true, length = 12)
    private String code;

    private Instant createdAt = Instant.now();

    protected Booking() {
    }

    public Booking(SurpriseBag bag, String code) {
        this.bag = bag;
        this.code = code;
    }

    public Long getId() { return id; }
    public SurpriseBag getBag() { return bag; }
    public String getCode() { return code; }
    public Instant getCreatedAt() { return createdAt; }
}
