package com.kharcha.kharcha.expense;

import com.kharcha.kharcha.category.CategoryRepository;
import com.kharcha.kharcha.common.*;
import com.kharcha.kharcha.expense.dto.*;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;

@Service
public class ExpenseService {

    private static final int MAX_PAGE_SIZE = 100;

    private final ExpenseRepository expenses;
    private final CategoryRepository categories;
    private final ApplicationEventPublisher events;

    public ExpenseService(ExpenseRepository expenses, CategoryRepository categories,
                          ApplicationEventPublisher events) {
        this.expenses = expenses;
        this.categories = categories;
        this.events = events;
    }

    @Transactional
    public ExpenseResponse create(Long userId, ExpenseRequest req) {
        Expense e = new Expense(userId);
        apply(e, userId, req);
        Expense saved = expenses.save(e);
        publishIfPending(saved);
        return ExpenseResponse.from(saved);
    }

    @Transactional
    public ExpenseResponse update(Long userId, Long id, ExpenseRequest req) {
        Expense e = find(userId, id);
        apply(e, userId, req);
        publishIfPending(e);
        return ExpenseResponse.from(e);
    }

    private void publishIfPending(Expense e) {
        if (e.getCategorizationStatus() == CategorizationStatus.PENDING) {
            events.publishEvent(new ExpenseNeedsCategory(e.getId()));
        }
    }

    @Transactional(readOnly = true)
    public ExpenseResponse get(Long userId, Long id) {
        return ExpenseResponse.from(find(userId, id));
    }

    @Transactional(readOnly = true)
    public PageResponse<ExpenseResponse> list(Long userId, Instant from, Instant to,
                                              Long categoryId, int page, int size) {
        if (from != null && to != null && !from.isBefore(to)) {
            throw new BadRequestException("'from' must be before 'to'");
        }
        Pageable pageable = PageRequest.of(Math.max(page, 0),
                Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                Sort.by(Sort.Order.desc("spentAt"), Sort.Order.desc("id")));
        return PageResponse.from(
                expenses.findAll(ExpenseSpecs.filter(userId, from, to, categoryId), pageable),
                ExpenseResponse::from);
    }

    @Transactional
    public void delete(Long userId, Long id) {
        expenses.delete(find(userId, id));
    }

    private Expense find(Long userId, Long id) {
        return expenses.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new NotFoundException("Expense not found"));
    }

    private void apply(Expense e, Long userId, ExpenseRequest req) {
        if (req.categoryId() != null) {
            categories.findAccessibleById(req.categoryId(), userId)
                    .orElseThrow(() -> new BadRequestException("Unknown category: " + req.categoryId()));
        }
        e.setAmountMinor(req.amountMinor());
        e.setCurrency(req.currency() != null ? req.currency() : "INR");
        e.setCategoryId(req.categoryId());
        e.setMerchant(req.merchant());
        e.setDescription(req.description());
        e.setSpentAt(req.spentAt() != null ? req.spentAt() : Instant.now());

        boolean hasText = notBlank(req.merchant()) || notBlank(req.description());
        if (req.categoryId() == null && hasText) {
            e.setCategorizationStatus(CategorizationStatus.PENDING);
            e.setCategorizationAttempts(0);
        } else {
            e.setCategorizationStatus(CategorizationStatus.NOT_NEEDED);
        }
    }

    private static boolean notBlank(String s) { return s != null && !s.isBlank(); }
}