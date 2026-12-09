package com.kharcha.kharcha.budget;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface BudgetRepository extends JpaRepository<Budget, Long> {
    List<Budget> findByUserIdOrderByIdAsc(Long userId);
    Optional<Budget> findByIdAndUserId(Long id, Long userId);
    // Derived queries turn a null categoryId into "IS NULL", so this covers the overall budget too.
    boolean existsByUserIdAndCategoryId(Long userId, Long categoryId);
}