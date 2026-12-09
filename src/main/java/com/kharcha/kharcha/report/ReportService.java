package com.kharcha.kharcha.report;

import com.kharcha.kharcha.category.Category;
import com.kharcha.kharcha.category.CategoryRepository;
import com.kharcha.kharcha.common.BadRequestException;
import com.kharcha.kharcha.common.Periods;
import com.kharcha.kharcha.expense.ExpenseRepository;
import com.kharcha.kharcha.report.dto.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class ReportService {

    private final ReportRepository reports;
    private final ExpenseRepository expenses;
    private final CategoryRepository categories;

    public ReportService(ReportRepository reports, ExpenseRepository expenses,
                         CategoryRepository categories) {
        this.reports = reports;
        this.expenses = expenses;
        this.categories = categories;
    }

    public SummaryResponse summary(Long userId, String month, String zoneId, String currency) {
        ZoneId zone = Periods.zone(zoneId);
        YearMonth ym = Periods.month(month, zone);
        String cur = currency(currency);

        Map<Long, Long> current = categoryTotals(userId, cur, Periods.of(ym, zone));
        Map<Long, Long> previous = categoryTotals(userId, cur, Periods.of(ym.minusMonths(1), zone));
        long total = sum(current);
        long prevTotal = sum(previous);

        Map<Long, String> names = categories.findAccessible(userId).stream()
                .collect(Collectors.toMap(Category::getId, Category::getName));

        List<CategoryBreakdown> rows = current.entrySet().stream()
                .map(e -> new CategoryBreakdown(
                        e.getKey(),
                        e.getKey() == null ? "Uncategorized" : names.getOrDefault(e.getKey(), "Unknown"),
                        e.getValue(),
                        (int) (e.getValue() * 100 / total)))
                .sorted(Comparator.comparingLong(CategoryBreakdown::totalMinor).reversed())
                .toList();

        Integer change = prevTotal == 0 ? null : (int) ((total - prevTotal) * 100 / prevTotal);
        return new SummaryResponse(ym.toString(), cur, zone.getId(), total, prevTotal, change, rows);
    }

    public SeriesResponse daily(Long userId, String month, String zoneId, String currency) {
        ZoneId zone = Periods.zone(zoneId);
        YearMonth ym = Periods.month(month, zone);
        String cur = currency(currency);
        Map<String, Long> data = buckets(userId, cur, Periods.of(ym, zone), zone, "YYYY-MM-DD");

        List<Point> points = new ArrayList<>();
        for (int d = 1; d <= ym.lengthOfMonth(); d++) {
            String label = ym.atDay(d).toString();             // 2026-12-07
            points.add(new Point(label, data.getOrDefault(label, 0L)));
        }
        return new SeriesResponse(cur, zone.getId(), points);
    }

    public SeriesResponse monthly(Long userId, Integer year, String zoneId, String currency) {
        ZoneId zone = Periods.zone(zoneId);
        int y = year != null ? year : Year.now(zone).getValue();
        String cur = currency(currency);
        Map<String, Long> data = buckets(userId, cur, Periods.ofYear(y, zone), zone, "YYYY-MM");

        List<Point> points = new ArrayList<>();
        for (int m = 1; m <= 12; m++) {
            String label = YearMonth.of(y, m).toString();      // 2026-03
            points.add(new Point(label, data.getOrDefault(label, 0L)));
        }
        return new SeriesResponse(cur, zone.getId(), points);
    }

    private Map<Long, Long> categoryTotals(Long userId, String cur, Periods.Range r) {
        Map<Long, Long> m = new HashMap<>();   // null key = uncategorized
        expenses.totalsByCategory(userId, cur, r.from(), r.to())
                .forEach(t -> m.put(t.getCategoryId(), t.getTotal()));
        return m;
    }

    private Map<String, Long> buckets(Long userId, String cur, Periods.Range r,
                                      ZoneId zone, String fmt) {
        Map<String, Long> m = new HashMap<>();
        reports.totalsByBucket(userId, cur, r.from(), r.to(), zone.getId(), fmt)
                .forEach(b -> m.put(b.getBucket(), b.getTotal()));
        return m;
    }

    private static long sum(Map<Long, Long> m) {
        return m.values().stream().mapToLong(Long::longValue).sum();
    }

    private static String currency(String c) {
        String cur = (c == null || c.isBlank()) ? "INR" : c.trim().toUpperCase();
        if (!cur.matches("[A-Z]{3}")) throw new BadRequestException("currency must be a 3-letter code");
        return cur;
    }
}