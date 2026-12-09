package com.kharcha.kharcha.budget.dto;

import com.kharcha.kharcha.budget.Budget;

public record BudgetResponse(Long id, Long categoryId, long limitMinor, String currency) {
    public static BudgetResponse from(Budget b) {
        return new BudgetResponse(b.getId(), b.getCategoryId(), b.getLimitMinor(), b.getCurrency());
    }
}