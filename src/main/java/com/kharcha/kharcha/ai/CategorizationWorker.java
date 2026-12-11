package com.kharcha.kharcha.ai;

import com.kharcha.kharcha.category.Category;
import com.kharcha.kharcha.category.CategoryRepository;
import com.kharcha.kharcha.expense.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class CategorizationWorker {

    private static final Logger log = LoggerFactory.getLogger(CategorizationWorker.class);
    private static final int MAX_LLM_ATTEMPTS = 3;

    private final ExpenseRepository expenses;
    private final CategoryRepository categories;
    private final KeywordCategorizer keywords;
    private final ObjectProvider<AnthropicCategorizer> llmProvider;
    private final CategorizationWriter writer;

    public CategorizationWorker(ExpenseRepository expenses, CategoryRepository categories,
                                KeywordCategorizer keywords,
                                ObjectProvider<AnthropicCategorizer> llmProvider,
                                CategorizationWriter writer) {
        this.expenses = expenses;
        this.categories = categories;
        this.keywords = keywords;
        this.llmProvider = llmProvider;
        this.writer = writer;
    }

    @Async("aiExecutor")
    public void processAsync(Long id) {
        try {
            process(id);
        } catch (RuntimeException e) {
            log.error("Categorization crashed for expense {}", id, e);   // stays PENDING; sweeper retries
        }
    }

    // Deliberately NOT transactional: no DB connection is held during the HTTP call.
    void process(Long id) {
        Expense e = expenses.findById(id).orElse(null);
        if (e == null || e.getCategorizationStatus() != CategorizationStatus.PENDING) return;

        List<Category> options = categories.findAccessible(e.getUserId());
        Optional<Category> pick = Optional.empty();
        boolean llmFailed = false;

        AnthropicCategorizer llm = llmProvider.getIfAvailable();
        if (llm != null) {
            try {
                pick = llm.categorize(e.getMerchant(), e.getDescription(), options);
            } catch (CategorizationException ex) {
                llmFailed = true;
                log.warn("LLM categorization failed for expense {}: {}", id, ex.getMessage());
            }
        }
        if (pick.isEmpty()) {
            pick = keywords.categorize(e.getMerchant(), e.getDescription(), options);
        }
        // LLM was down and rules found nothing: keep PENDING and retry later, up to the attempt limit.
        if (pick.isEmpty() && llmFailed && e.getCategorizationAttempts() + 1 < MAX_LLM_ATTEMPTS) {
            writer.recordFailedAttempt(id);
            return;
        }
        writer.complete(id, pick.map(Category::getId).orElse(null));   // null = stays "Uncategorized"
    }
}