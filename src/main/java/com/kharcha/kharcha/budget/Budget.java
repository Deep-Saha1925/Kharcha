package com.kharcha.kharcha.budget;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "budgets")
public class Budget {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false, updatable = false)
    private Long userId;

    @Column(name = "category_id", updatable = false)
    private Long categoryId;

    @Column(name = "limit_minor", nullable = false)
    private long limitMinor;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected Budget() {}

    public Budget(Long userId, Long categoryId, long limitMinor, String currency) {
        this.userId = userId;
        this.categoryId = categoryId;
        this.limitMinor = limitMinor;
        this.currency = currency;
    }

    @PreUpdate
    void onUpdate() { this.updatedAt = Instant.now(); }

    public Long getId() { return id; }
    public Long getCategoryId() { return categoryId; }
    public long getLimitMinor() { return limitMinor; }
    public String getCurrency() { return currency; }

    public void setLimitMinor(long limitMinor) { this.limitMinor = limitMinor; }
    public void setCurrency(String currency) { this.currency = currency; }
}