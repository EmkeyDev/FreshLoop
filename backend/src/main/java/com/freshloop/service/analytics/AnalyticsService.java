package com.freshloop.service.analytics;

import com.freshloop.model.Booking;
import com.freshloop.model.DailySale;
import com.freshloop.repository.BookingRepository;
import com.freshloop.repository.DailySaleRepository;
import com.freshloop.service.forecast.ForecastService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

/** Сводка для владельца: продажи, остатки, потери, лучшие товары, дни недели, сюрприз-пакеты. */
@Service
public class AnalyticsService {

    /** Комиссия FreshLoop с проданного сюрприз-пакета. */
    public static final double BAG_COMMISSION = 0.12;

    public record Totals(int soldUnits, long revenue, int leftoverUnits, long wasteCost) {
    }

    public record ProductStat(String product, int sold, int leftover, long revenue, double leftoverShare) {
    }

    public record Week(LocalDate start, int leftoverUnits, long wasteCost) {
    }

    public record Bags(int booked, long revenue, long cafeIncome, long commission) {
    }

    /** Итог одного дня по всем товарам — для календаря остатков. */
    public record Day(LocalDate date, int sold, int leftover) {
    }

    public record Summary(LocalDate from, LocalDate to, int days, Totals current, Totals previous,
                          List<ProductStat> products, double[] avgSoldByWeekday, List<Week> weeks,
                          List<Day> recentDays, Bags bags) {
    }

    private final DailySaleRepository sales;
    private final BookingRepository bookings;

    public AnalyticsService(DailySaleRepository sales, BookingRepository bookings) {
        this.sales = sales;
        this.bookings = bookings;
    }

    @Transactional(readOnly = true)
    public Optional<Summary> summary(int days) {
        Optional<LocalDate> last = sales.findLastDate();
        if (last.isEmpty()) return Optional.empty();
        LocalDate to = last.get();
        LocalDate from = to.minusDays(days - 1L);
        List<DailySale> cur = sales.findByDateBetweenOrderByDateAsc(from, to);
        List<DailySale> prev = sales.findByDateBetweenOrderByDateAsc(from.minusDays(days), from.minusDays(1));

        Map<String, int[]> per = new LinkedHashMap<>();   // sold, leftover
        Map<String, Long> rev = new HashMap<>();
        double[] byDow = new double[7];
        Set<LocalDate>[] daysByDow = newDaySets();
        for (DailySale s : cur) {
            String name = s.getProduct().getName();
            int[] a = per.computeIfAbsent(name, k -> new int[2]);
            a[0] += s.getSold();
            a[1] += s.leftover();
            rev.merge(name, (long) s.getSold() * price(s), Long::sum);
            int d = s.getDate().getDayOfWeek().getValue() - 1;
            byDow[d] += s.getSold();
            daysByDow[d].add(s.getDate());
        }
        for (int d = 0; d < 7; d++) byDow[d] = daysByDow[d].isEmpty() ? 0 : Math.round(byDow[d] / daysByDow[d].size());

        List<ProductStat> stats = per.entrySet().stream()
                .map(e -> {
                    int sold = e.getValue()[0], left = e.getValue()[1];
                    return new ProductStat(e.getKey(), sold, left, rev.getOrDefault(e.getKey(), 0L),
                            sold + left == 0 ? 0 : Math.round(1000.0 * left / (sold + left)) / 1000.0);
                })
                .sorted(Comparator.comparingInt(ProductStat::sold).reversed())
                .toList();

        // 8 последних недель, заканчивая последним днём с данными
        List<Week> weeks = new ArrayList<>();
        LocalDate wStart = to.minusDays(8 * 7 - 1L);
        Map<Long, int[]> wl = new HashMap<>();
        Map<Long, Long> wc = new HashMap<>();
        for (DailySale s : sales.findByDateBetweenOrderByDateAsc(wStart, to)) {
            long i = ChronoUnit.DAYS.between(wStart, s.getDate()) / 7;
            wl.computeIfAbsent(i, k -> new int[1])[0] += s.leftover();
            wc.merge(i, Math.round(s.leftover() * price(s) * ForecastService.COST_SHARE), Long::sum);
        }
        for (long i = 0; i < 8; i++) weeks.add(new Week(wStart.plusDays(i * 7), wl.getOrDefault(i, new int[1])[0], wc.getOrDefault(i, 0L)));

        // Последние 6 недель по дням (для календаря), независимо от выбранного периода
        Map<LocalDate, int[]> byDay = new TreeMap<>();
        for (DailySale x : sales.findByDateBetweenOrderByDateAsc(to.minusDays(41), to)) {
            int[] a = byDay.computeIfAbsent(x.getDate(), k -> new int[2]);
            a[0] += x.getSold();
            a[1] += x.leftover();
        }
        List<Day> recentDays = byDay.entrySet().stream().map(e -> new Day(e.getKey(), e.getValue()[0], e.getValue()[1])).toList();

        List<Booking> b = bookings.findAll();
        long bagRevenue = b.stream().mapToLong(x -> x.getBag().getPrice()).sum();
        long commission = Math.round(bagRevenue * BAG_COMMISSION);
        Bags bags = new Bags(b.size(), bagRevenue, bagRevenue - commission, commission);

        return Optional.of(new Summary(from, to, days, totals(cur), totals(prev), stats, byDow, weeks, recentDays, bags));
    }

    private static Totals totals(List<DailySale> rows) {
        int sold = 0, left = 0;
        long revenue = 0, waste = 0;
        for (DailySale s : rows) {
            sold += s.getSold();
            left += s.leftover();
            revenue += (long) s.getSold() * price(s);
            waste += Math.round(s.leftover() * price(s) * ForecastService.COST_SHARE);
        }
        return new Totals(sold, revenue, left, waste);
    }

    private static int price(DailySale s) {
        return s.getProduct().getPrice() == null ? 0 : s.getProduct().getPrice();
    }

    @SuppressWarnings("unchecked")
    private static Set<LocalDate>[] newDaySets() {
        Set<LocalDate>[] a = new Set[7];
        for (int i = 0; i < 7; i++) a[i] = new HashSet<>();
        return a;
    }
}
