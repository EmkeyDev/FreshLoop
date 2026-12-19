package com.freshloop.repository;

import com.freshloop.model.DailySale;
import com.freshloop.model.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface DailySaleRepository extends JpaRepository<DailySale, Long> {
    Optional<DailySale> findByDateAndProduct(LocalDate date, Product product);

    List<DailySale> findByProductOrderByDateAsc(Product product);

    List<DailySale> findByDateBetweenOrderByDateAsc(LocalDate from, LocalDate to);

    @Query("select max(s.date) from DailySale s")
    Optional<LocalDate> findLastDate();
}
