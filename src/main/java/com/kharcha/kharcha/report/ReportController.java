package com.kharcha.kharcha.report;

import com.kharcha.kharcha.report.dto.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/reports")
public class ReportController {

    private final ReportService service;

    public ReportController(ReportService service) {
        this.service = service;
    }

    @GetMapping("/summary")
    public SummaryResponse summary(@AuthenticationPrincipal Long userId,
                                   @RequestParam(required = false) String month,
                                   @RequestParam(required = false) String zone,
                                   @RequestParam(required = false) String currency) {
        return service.summary(userId, month, zone, currency);
    }

    @GetMapping("/daily")
    public SeriesResponse daily(@AuthenticationPrincipal Long userId,
                                @RequestParam(required = false) String month,
                                @RequestParam(required = false) String zone,
                                @RequestParam(required = false) String currency) {
        return service.daily(userId, month, zone, currency);
    }

    @GetMapping("/monthly")
    public SeriesResponse monthly(@AuthenticationPrincipal Long userId,
                                  @RequestParam(required = false) Integer year,
                                  @RequestParam(required = false) String zone,
                                  @RequestParam(required = false) String currency) {
        return service.monthly(userId, year, zone, currency);
    }
}