package com.expensetracker.insight.dto;

import java.math.BigDecimal;

public record CategoryBreakdown(
        Long categoryId,
        String categoryName,
        String categoryIcon,
        BigDecimal amount,
        double percentageOfTotal,
        long expenseCount
) {}
