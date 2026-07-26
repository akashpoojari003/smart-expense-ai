package com.expensetracker.insight.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Mirrors expense-service's DTO of the same name - this is the contract for the
 * GET /api/dashboard/summary call made via ExpenseServiceClient. Kept as an independent
 * copy (rather than a shared library) so the two services can evolve without a hard
 * compile-time coupling; if the shape drifts, integration tests should catch it.
 */
public record DashboardSummaryResponse(
        LocalDate periodStart,
        LocalDate periodEnd,
        BigDecimal totalAmount,
        long totalExpenseCount,
        BigDecimal previousPeriodAmount,
        Double percentChangeVsPrevious,
        List<CategoryBreakdown> categoryBreakdown
) {}
