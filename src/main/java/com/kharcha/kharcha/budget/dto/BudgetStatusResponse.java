package com.kharcha.kharcha.budget.dto;

public record BudgetStatusResponse(Long budgetId, Long categoryId, String currency,
                                   long limitMinor, long spentMinor, long remainingMinor,
                                   int percentUsed, boolean overBudget) {}