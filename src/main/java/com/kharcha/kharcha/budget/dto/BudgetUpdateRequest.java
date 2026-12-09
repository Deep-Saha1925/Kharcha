package com.kharcha.kharcha.budget.dto;

import jakarta.validation.constraints.*;

public record BudgetUpdateRequest(
        @NotNull @Positive Long limitMinor,
        @Pattern(regexp = "[A-Z]{3}", message = "must be a 3-letter uppercase code, e.g. INR") String currency) {}