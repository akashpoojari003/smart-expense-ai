package com.expensetracker.expense.dto;

import java.math.BigDecimal;

public record CategoryBreakdown(
        Long categoryId,
        String categoryName,
        String categoryIcon,
        BigDecimal amount,
        double percentageOfTotal,
        long expenseCount
) {}
