package com.kharcha.kharcha.expense.dto;

import com.kharcha.kharcha.expense.Expense;
import java.time.Instant;

public record ExpenseResponse(Long id, long amountMinor, String currency, Long categoryId,
                              String merchant, String description, Instant spentAt,
                              String source, Instant createdAt, String categorizationStatus) {
    public static ExpenseResponse from(Expense e) {
        return new ExpenseResponse(e.getId(), e.getAmountMinor(), e.getCurrency(),
                e.getCategoryId(), e.getMerchant(), e.getDescription(), e.getSpentAt(),
                e.getSource().name(), e.getCreatedAt(), e.getCategorizationStatus().name());
    }
}