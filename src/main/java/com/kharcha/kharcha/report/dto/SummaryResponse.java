package com.kharcha.kharcha.report.dto;

import java.util.List;

public record SummaryResponse(String month, String currency, String zone,
                              long totalMinor, long previousMonthTotalMinor,
                              Integer changePercent,   // null when last month was 0
                              List<CategoryBreakdown> byCategory) {}