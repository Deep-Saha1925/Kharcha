package com.kharcha.kharcha.expense;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface ExpenseRepository
        extends JpaRepository<Expense, Long>, JpaSpecificationExecutor<Expense> {

    Optional<Expense> findByIdAndUserId(Long id, Long userId);

    interface CategoryTotal {
        Long getCategoryId();
        Long getTotal();
    }

    @Query("select e.categoryId as categoryId, sum(e.amountMinor) as total " +
            "from Expense e " +
            "where e.userId = :userId and e.currency = :currency " +
            "and e.spentAt >= :from and e.spentAt < :to " +
            "group by e.categoryId")
    List<CategoryTotal> totalsByCategory(@Param("userId") Long userId,
                                         @Param("currency") String currency,
                                         @Param("from") Instant from,
                                         @Param("to") Instant to);
}