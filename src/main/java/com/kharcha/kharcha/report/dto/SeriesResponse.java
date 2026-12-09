package com.kharcha.kharcha.report.dto;

import java.util.List;

public record SeriesResponse(String currency, String zone, List<Point> points) {}