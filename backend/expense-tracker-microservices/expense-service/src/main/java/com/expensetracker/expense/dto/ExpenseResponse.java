package com.expensetracker.expense.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record ExpenseResponse(
        Long id,
        BigDecimal amount,
        String description,
        Long categoryId,
        String categoryName,
        String categoryIcon,
        Double aiConfidenceScore,
        String paymentMethod,
        LocalDate expenseDate,
        Instant createdAt,
        Instant updatedAt
) {}
