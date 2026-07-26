package com.expensetracker.expense.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record DashboardSummaryResponse(
        LocalDate periodStart,
        LocalDate periodEnd,
        BigDecimal totalAmount,
        long totalExpenseCount,
        BigDecimal previousPeriodAmount,
        Double percentChangeVsPrevious,   // null if there's no previous-period data to compare
        List<CategoryBreakdown> categoryBreakdown
) {}
