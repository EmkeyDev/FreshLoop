package com.freshloop.repository;

import com.freshloop.model.SurpriseBag;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface SurpriseBagRepository extends JpaRepository<SurpriseBag, Long> {
    List<SurpriseBag> findByPickupDateGreaterThanEqualOrderByCreatedAtDesc(LocalDate date);
}
