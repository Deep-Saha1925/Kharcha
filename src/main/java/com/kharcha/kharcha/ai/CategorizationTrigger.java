package com.kharcha.kharcha.ai;

import com.kharcha.kharcha.expense.ExpenseNeedsCategory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class CategorizationTrigger {

    private static final Logger log = LoggerFactory.getLogger(CategorizationTrigger.class);
    private final CategorizationWorker worker;

    public CategorizationTrigger(CategorizationWorker worker) {
        this.worker = worker;
    }

    /** Fires only after the expense is committed, so the worker is guaranteed to find the row. */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onExpenseSaved(ExpenseNeedsCategory event) {
        try {
            worker.processAsync(event.expenseId());
        } catch (TaskRejectedException e) {
            log.warn("AI queue full; expense {} will be picked up by the sweeper", event.expenseId());
        }
    }
}