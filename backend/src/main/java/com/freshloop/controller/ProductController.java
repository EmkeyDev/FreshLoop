package com.freshloop.controller;

import com.freshloop.model.Product;
import com.freshloop.repository.ProductRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.NoSuchElementException;

/** Товары: появляются при импорте или добавляются вручную; можно поправить цену и «сколько печём обычно». */
@RestController
@RequestMapping("/api/products")
public class ProductController {

    public record ProductUpdate(@Min(0) Integer price, @Min(0) Integer usualBake) {
    }

    public record NewProduct(@NotBlank @Size(max = 120) String name, @Min(0) Integer price, @Min(0) Integer usualBake) {
    }

    private final ProductRepository products;

    public ProductController(ProductRepository products) {
        this.products = products;
    }

    @GetMapping
    public List<Product> all() {
        return products.findAll();
    }

    /** Новый товар — например, из отчёта за смену, если его ещё не было в продажах. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Product create(@Valid @RequestBody NewProduct body) {
        String name = body.name().trim().replaceAll("\\s+", " ");
        if (products.findByNameIgnoreCase(name).isPresent()) throw new IllegalStateException("Товар «" + name + "» уже есть");
        Product p = new Product(name, body.price());
        p.setUsualBake(body.usualBake());
        return products.save(p);
    }

    @PatchMapping("/{id}")
    public Product update(@PathVariable long id, @Valid @RequestBody ProductUpdate body) {
        Product p = products.findById(id).orElseThrow(() -> new NoSuchElementException("Товар не найден"));
        if (body.price() != null) p.setPrice(body.price());
        if (body.usualBake() != null) p.setUsualBake(body.usualBake());
        return products.save(p);
    }
}
