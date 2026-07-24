package com.expensetracker.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ExpenseRequest(
        @NotNull(message = "Amount is required")
        @DecimalMin(value = "0.01", message = "Amount must be greater than 0")
        BigDecimal amount,

        @NotBlank(message = "Description is required")
        String description,

        // Optional - if null, Week 3's AI auto-categorization will fill this in
        Long categoryId,

        String paymentMethod,

        @NotNull(message = "Expense date is required")
        LocalDate expenseDate
) {}
