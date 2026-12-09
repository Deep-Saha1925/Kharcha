package com.kharcha.kharcha.budget;

import com.kharcha.kharcha.budget.dto.*;
import com.kharcha.kharcha.category.CategoryRepository;
import com.kharcha.kharcha.common.*;
import com.kharcha.kharcha.expense.ExpenseRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.time.format.DateTimeParseException;
import java.util.*;

@Service
public class BudgetService {

    private final BudgetRepository budgets;
    private final CategoryRepository categories;
    private final ExpenseRepository expenses;

    public BudgetService(BudgetRepository budgets, CategoryRepository categories,
                         ExpenseRepository expenses) {
        this.budgets = budgets;
        this.categories = categories;
        this.expenses = expenses;
    }

    @Transactional
    public BudgetResponse create(Long userId, BudgetRequest req) {
        if (req.categoryId() != null) {
            categories.findAccessibleById(req.categoryId(), userId)
                    .orElseThrow(() -> new BadRequestException("Unknown category: " + req.categoryId()));
        }
        if (budgets.existsByUserIdAndCategoryId(userId, req.categoryId())) {
            throw new ConflictException("A budget already exists for this category");
        }
        String currency = req.currency() != null ? req.currency() : "INR";
        return BudgetResponse.from(
                budgets.save(new Budget(userId, req.categoryId(), req.limitMinor(), currency)));
    }

    @Transactional(readOnly = true)
    public List<BudgetResponse> list(Long userId) {
        return budgets.findByUserIdOrderByIdAsc(userId).stream().map(BudgetResponse::from).toList();
    }

    @Transactional
    public BudgetResponse update(Long userId, Long id, BudgetUpdateRequest req) {
        Budget b = find(userId, id);
        b.setLimitMinor(req.limitMinor());
        if (req.currency() != null) b.setCurrency(req.currency());
        return BudgetResponse.from(b);
    }

    @Transactional
    public void delete(Long userId, Long id) {
        budgets.delete(find(userId, id));
    }

    @Transactional(readOnly = true)
    public List<BudgetStatusResponse> status(Long userId, String month, String zoneId) {
        ZoneId zone = parseZone(zoneId);
        YearMonth ym = parseMonth(month, zone);
        Instant from = ym.atDay(1).atStartOfDay(zone).toInstant();
        Instant to = ym.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant();

        // currency -> (categoryId -> total); one aggregate query per distinct currency
        Map<String, Map<Long, Long>> totals = new HashMap<>();

        return budgets.findByUserIdOrderByIdAsc(userId).stream().map(b -> {
            Map<Long, Long> byCategory = totals.computeIfAbsent(b.getCurrency(), cur -> {
                Map<Long, Long> m = new HashMap<>();   // HashMap allows the null key (uncategorized)
                expenses.totalsByCategory(userId, cur, from, to)
                        .forEach(t -> m.put(t.getCategoryId(), t.getTotal()));
                return m;
            });
            long spent = b.getCategoryId() == null
                    ? byCategory.values().stream().mapToLong(Long::longValue).sum()
                    : byCategory.getOrDefault(b.getCategoryId(), 0L);
            int percent = (int) (spent * 100 / b.getLimitMinor());
            return new BudgetStatusResponse(b.getId(), b.getCategoryId(), b.getCurrency(),
                    b.getLimitMinor(), spent, b.getLimitMinor() - spent, percent,
                    spent > b.getLimitMinor());
        }).toList();
    }

    private Budget find(Long userId, Long id) {
        return budgets.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new NotFoundException("Budget not found"));
    }

    private static ZoneId parseZone(String zoneId) {
        if (zoneId == null || zoneId.isBlank()) return ZoneOffset.UTC;
        try {
            return ZoneId.of(zoneId);
        } catch (DateTimeException e) {
            throw new BadRequestException("Invalid zone: " + zoneId);
        }
    }

    private static YearMonth parseMonth(String month, ZoneId zone) {
        if (month == null || month.isBlank()) return YearMonth.now(zone);
        try {
            return YearMonth.parse(month);   // format: 2026-12
        } catch (DateTimeParseException e) {
            throw new BadRequestException("month must look like 2026-12");
        }
    }
}