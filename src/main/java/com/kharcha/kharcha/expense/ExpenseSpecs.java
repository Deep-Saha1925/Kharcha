package com.kharcha.kharcha.expense;

import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

final class ExpenseSpecs {

    private ExpenseSpecs() {}

    static Specification<Expense> filter(Long userId, Instant from, Instant to, Long categoryId) {
        return (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            p.add(cb.equal(root.get("userId"), userId)); // ownership: always applied
            if (from != null) p.add(cb.greaterThanOrEqualTo(root.get("spentAt"), from));
            if (to != null) p.add(cb.lessThan(root.get("spentAt"), to)); // 'to' is exclusive
            if (categoryId != null) p.add(cb.equal(root.get("categoryId"), categoryId));
            return cb.and(p.toArray(new Predicate[0]));
        };
    }
}