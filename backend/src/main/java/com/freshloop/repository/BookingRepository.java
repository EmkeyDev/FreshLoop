package com.freshloop.repository;

import com.freshloop.model.Booking;
import com.freshloop.model.SurpriseBag;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {
    long countByBag(SurpriseBag bag);

    Optional<Booking> findByCode(String code);

    boolean existsByCode(String code);

    List<Booking> findAllByOrderByCreatedAtDesc();

    void deleteByBag(SurpriseBag bag);
}
