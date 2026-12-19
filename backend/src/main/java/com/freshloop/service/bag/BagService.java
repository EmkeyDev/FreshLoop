package com.freshloop.service.bag;

import com.freshloop.model.Booking;
import com.freshloop.model.SurpriseBag;
import com.freshloop.repository.BookingRepository;
import com.freshloop.repository.SurpriseBagRepository;
import com.freshloop.service.analytics.AnalyticsService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.NoSuchElementException;

/** Сюрприз-пакеты: кафе выставляет, покупатель бронирует и забирает по коду. */
@Service
public class BagService {

    public record BagView(long id, String cafeName, String contents, int foodValue, int price, int discountPercent,
                          int quantity, int left, LocalDate pickupDate, LocalTime pickupFrom, long cafeGetsPerBag) {
    }

    public record BookingView(String code, long bagId, String cafeName, int price, LocalDate pickupDate, LocalTime pickupFrom) {
    }

    private final SurpriseBagRepository bags;
    private final BookingRepository bookings;
    private final SecureRandom random = new SecureRandom();

    public BagService(SurpriseBagRepository bags, BookingRepository bookings) {
        this.bags = bags;
        this.bookings = bookings;
    }

    @Transactional(readOnly = true)
    public List<BagView> active(LocalDate today) {
        return bags.findByPickupDateGreaterThanEqualOrderByCreatedAtDesc(today).stream().map(this::view).toList();
    }

    @Transactional
    public BagView create(String cafeName, String contents, int foodValue, int price, int quantity,
                          LocalDate date, LocalTime from) {
        if (price >= foodValue) throw new IllegalArgumentException("Цена пакета должна быть ниже стоимости еды внутри");
        return view(bags.save(new SurpriseBag(cafeName, contents, foodValue, price, quantity, date, from)));
    }

    @Transactional
    public void delete(long id) {
        SurpriseBag bag = bags.findById(id).orElseThrow(() -> new NoSuchElementException("Пакет не найден"));
        bookings.deleteByBag(bag);
        bags.delete(bag);
    }

    @Transactional
    public BookingView book(long bagId) {
        SurpriseBag bag = bags.findById(bagId).orElseThrow(() -> new NoSuchElementException("Пакет не найден"));
        if (bookings.countByBag(bag) >= bag.getQuantity()) throw new IllegalStateException("Эти пакеты уже разобрали");
        String code;
        do {
            code = "FL-" + (1000 + random.nextInt(9000));
        } while (bookings.existsByCode(code));
        return view(bookings.save(new Booking(bag, code)));
    }

    @Transactional
    public void cancel(String code) {
        bookings.delete(bookings.findByCode(code).orElseThrow(() -> new NoSuchElementException("Бронь не найдена")));
    }

    @Transactional(readOnly = true)
    public List<BookingView> bookings() {
        return bookings.findAllByOrderByCreatedAtDesc().stream().map(this::view).toList();
    }

    private BagView view(SurpriseBag b) {
        int left = (int) (b.getQuantity() - bookings.countByBag(b));
        int discount = (int) Math.round(100.0 * (1 - (double) b.getPrice() / b.getFoodValue()));
        long cafeGets = Math.round(b.getPrice() * (1 - AnalyticsService.BAG_COMMISSION));
        return new BagView(b.getId(), b.getCafeName(), b.getContents(), b.getFoodValue(), b.getPrice(), discount,
                b.getQuantity(), left, b.getPickupDate(), b.getPickupFrom(), cafeGets);
    }

    private BookingView view(Booking k) {
        SurpriseBag b = k.getBag();
        return new BookingView(k.getCode(), b.getId(), b.getCafeName(), b.getPrice(), b.getPickupDate(), b.getPickupFrom());
    }
}
