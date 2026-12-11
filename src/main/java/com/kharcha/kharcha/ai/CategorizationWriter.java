package com.kharcha.kharcha.ai;

import com.kharcha.kharcha.expense.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CategorizationWriter {

    private final ExpenseRepository expenses;

    public CategorizationWriter(ExpenseRepository expenses) {
        this.expenses = expenses;
    }

    /** Applies the result only if the expense is still PENDING (the user may have edited it meanwhile). */
    @Transactional
    public void complete(Long id, Long categoryId) {
        expenses.findForUpdate(id)
                .filter(e -> e.getCategorizationStatus() == CategorizationStatus.PENDING)
                .ifPresent(e -> {
                    e.setCategoryId(categoryId);
                    e.setCategorizationStatus(CategorizationStatus.DONE);
                });
    }

    @Transactional
    public void recordFailedAttempt(Long id) {
        expenses.findForUpdate(id)
                .filter(e -> e.getCategorizationStatus() == CategorizationStatus.PENDING)
                .ifPresent(e -> e.setCategorizationAttempts(e.getCategorizationAttempts() + 1));
    }
}