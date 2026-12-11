package com.kharcha.kharcha.expense;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "expenses")
public class Expense {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false, updatable = false)
    private Long userId;

    @Column(name = "category_id")
    private Long categoryId;

    @Column(name = "amount_minor", nullable = false)
    private long amountMinor;

    @Column(nullable = false, length = 3)
    private String currency;

    private String merchant;
    private String description;

    @Column(name = "spent_at", nullable = false)
    private Instant spentAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ExpenseSource source = ExpenseSource.MANUAL;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected Expense() {}

    public Expense(Long userId) { this.userId = userId; }

    @PreUpdate
    void onUpdate() { this.updatedAt = Instant.now(); }

    @Enumerated(EnumType.STRING)
    @Column(name = "categorization_status", nullable = false, length = 20)
    private CategorizationStatus categorizationStatus = CategorizationStatus.NOT_NEEDED;

    @Column(name = "categorization_attempts", nullable = false)
    private int categorizationAttempts = 0;

    public CategorizationStatus getCategorizationStatus() { return categorizationStatus; }
    public int getCategorizationAttempts() { return categorizationAttempts; }
    public void setCategorizationStatus(CategorizationStatus s) { this.categorizationStatus = s; }
    public void setCategorizationAttempts(int n) { this.categorizationAttempts = n; }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public Long getCategoryId() { return categoryId; }
    public long getAmountMinor() { return amountMinor; }
    public String getCurrency() { return currency; }
    public String getMerchant() { return merchant; }
    public String getDescription() { return description; }
    public Instant getSpentAt() { return spentAt; }
    public ExpenseSource getSource() { return source; }
    public Instant getCreatedAt() { return createdAt; }

    public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }
    public void setAmountMinor(long amountMinor) { this.amountMinor = amountMinor; }
    public void setCurrency(String currency) { this.currency = currency; }
    public void setMerchant(String merchant) { this.merchant = merchant; }
    public void setDescription(String description) { this.description = description; }
    public void setSpentAt(Instant spentAt) { this.spentAt = spentAt; }
}