package com.freshloop.service.excel;

import com.freshloop.model.Weather;

import java.time.LocalDate;

/**
 * Одна строка формата FreshLoop: то, к чему приводится любой отчёт (шаблон, касса, ручной ввод).
 * Обязательны дата, товар и «продано», остальное может быть null.
 */
public record SalesRow(LocalDate date, String product, Integer baked, int sold, Integer wasted,
                       Integer price, Weather weather, Integer temperature) {
}
