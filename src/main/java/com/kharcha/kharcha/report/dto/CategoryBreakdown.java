package com.kharcha.kharcha.report.dto;

public record CategoryBreakdown(Long categoryId, String categoryName, long totalMinor, int percentOfTotal) {}