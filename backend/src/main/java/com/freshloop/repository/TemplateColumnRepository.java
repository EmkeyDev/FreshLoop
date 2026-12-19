package com.freshloop.repository;

import com.freshloop.model.TemplateColumn;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TemplateColumnRepository extends JpaRepository<TemplateColumn, Long> {
    List<TemplateColumn> findAllByOrderByPositionAsc();
}
