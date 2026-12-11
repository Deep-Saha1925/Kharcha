package com.kharcha.kharcha.ai;

import com.kharcha.kharcha.expense.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import java.time.Instant;

@Component
public class CategorizationSweeper {

    private static final Logger log = LoggerFactory.getLogger(CategorizationSweeper.class);

    private final ExpenseRepository expenses;
    private final CategorizationWorker worker;
    private final long retryAfterSeconds;

    public CategorizationSweeper(ExpenseRepository expenses, CategorizationWorker worker,
                                 @Value("${kharcha.ai.retry-after-seconds}") long retryAfterSeconds) {
        this.expenses = expenses;
        this.worker = worker;
        this.retryAfterSeconds = retryAfterSeconds;
    }

    @Scheduled(fixedDelayString = "${kharcha.ai.sweep-interval-ms}")
    public void sweep() {
        Instant cutoff = Instant.now().minusSeconds(retryAfterSeconds);
        for (Long id : expenses.findIdsByStatusCreatedBefore(
                CategorizationStatus.PENDING, cutoff, PageRequest.of(0, 50))) {
            try {
                worker.processAsync(id);
            } catch (TaskRejectedException e) {
                log.warn("AI queue full during sweep; will retry next cycle");
                return;
            }
        }
    }
}