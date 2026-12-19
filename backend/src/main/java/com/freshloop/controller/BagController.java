package com.freshloop.controller;

import com.freshloop.service.bag.BagService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/** Сюрприз-пакеты и брони. */
@RestController
@RequestMapping("/api")
public class BagController {

    public record NewBag(@NotBlank @Size(max = 120) String cafeName,
                         @Size(max = 200) String contents,
                         @Min(100) int foodValue,
                         @Min(50) int price,
                         @Min(1) @Max(50) int quantity,
                         LocalDate pickupDate,
                         LocalTime pickupFrom) {
    }

    private final BagService bags;
    private final Clock clock;

    public BagController(BagService bags, Clock clock) {
        this.bags = bags;
        this.clock = clock;
    }

    @GetMapping("/bags")
    public List<BagService.BagView> active() {
        return bags.active(LocalDate.now(clock));
    }

    @PostMapping("/bags")
    @ResponseStatus(HttpStatus.CREATED)
    public BagService.BagView create(@Valid @RequestBody NewBag b) {
        return bags.create(b.cafeName(), b.contents(), b.foodValue(), b.price(), b.quantity(),
                b.pickupDate() != null ? b.pickupDate() : LocalDate.now(clock),
                b.pickupFrom() != null ? b.pickupFrom() : LocalTime.of(19, 0));
    }

    @DeleteMapping("/bags/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id) {
        bags.delete(id);
    }

    @PostMapping("/bags/{id}/book")
    @ResponseStatus(HttpStatus.CREATED)
    public BagService.BookingView book(@PathVariable long id) {
        return bags.book(id);
    }

    @GetMapping("/bookings")
    public List<BagService.BookingView> bookings() {
        return bags.bookings();
    }

    @DeleteMapping("/bookings/{code}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancel(@PathVariable String code) {
        bags.cancel(code);
    }
}
