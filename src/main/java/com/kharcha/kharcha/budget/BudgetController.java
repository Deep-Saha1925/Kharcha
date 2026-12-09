package com.kharcha.kharcha.budget;

import com.kharcha.kharcha.budget.dto.*;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/budgets")
public class BudgetController {

    private final BudgetService service;

    public BudgetController(BudgetService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<BudgetResponse> create(@AuthenticationPrincipal Long userId,
                                                 @Valid @RequestBody BudgetRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(userId, req));
    }

    @GetMapping
    public List<BudgetResponse> list(@AuthenticationPrincipal Long userId) {
        return service.list(userId);
    }

    @GetMapping("/status")
    public List<BudgetStatusResponse> status(@AuthenticationPrincipal Long userId,
                                             @RequestParam(required = false) String month,
                                             @RequestParam(required = false) String zone) {
        return service.status(userId, month, zone);
    }

    @PutMapping("/{id}")
    public BudgetResponse update(@AuthenticationPrincipal Long userId, @PathVariable Long id,
                                 @Valid @RequestBody BudgetUpdateRequest req) {
        return service.update(userId, id, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Long userId, @PathVariable Long id) {
        service.delete(userId, id);
    }
}