package com.kharcha.kharcha.expense.dto;

import jakarta.validation.constraints.*;
import java.time.Instant;

public record ExpenseRequest(
        @NotNull @Positive Long amountMinor,
        @Pattern(regexp = "[A-Z]{3}", message = "must be a 3-letter uppercase code, e.g. INR") String currency,
        Long categoryId,
        @Size(max = 120) String merchant,
        @Size(max = 500) String description,
        Instant spentAt) {}