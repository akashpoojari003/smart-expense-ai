package com.expensetracker.expense.service;

import com.expensetracker.expense.dto.CategoryBreakdown;
import com.expensetracker.expense.dto.DashboardSummaryResponse;
import com.expensetracker.expense.repository.ExpenseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final ExpenseRepository expenseRepository;

    public DashboardSummaryResponse getMonthlySummary(Long userId, YearMonth month) {
        LocalDate start = month.atDay(1);
        LocalDate end = month.atEndOfMonth();

        BigDecimal total = expenseRepository.sumAmountByUserAndDateRange(userId, start, end);
        long count = expenseRepository.countByUserIdAndExpenseDateBetween(userId, start, end);

        YearMonth previousMonth = month.minusMonths(1);
        BigDecimal previousTotal = expenseRepository.sumAmountByUserAndDateRange(
                userId, previousMonth.atDay(1), previousMonth.atEndOfMonth());

        Double percentChange = calculatePercentChange(previousTotal, total);

        List<CategoryBreakdown> breakdown = expenseRepository
                .sumAmountByCategoryForUserAndDateRange(userId, start, end)
                .stream()
                .map(row -> mapToBreakdown(row, total))
                .toList();

        return new DashboardSummaryResponse(start, end, total, count, previousTotal, percentChange, breakdown);
    }

    private CategoryBreakdown mapToBreakdown(Object[] row, BigDecimal total) {
        Long categoryId = (Long) row[0];
        String categoryName = (String) row[1];
        String categoryIcon = (String) row[2];
        BigDecimal amount = (BigDecimal) row[3];
        Long expenseCount = (Long) row[4];

        double percentage = (total.compareTo(BigDecimal.ZERO) > 0)
                ? amount.divide(total, 4, RoundingMode.HALF_UP).doubleValue() * 100
                : 0.0;

        return new CategoryBreakdown(
                categoryId,
                categoryName != null ? categoryName : "Uncategorized",
                categoryIcon != null ? categoryIcon : "\u2754",
                amount,
                percentage,
                expenseCount
        );
    }

    private Double calculatePercentChange(BigDecimal previous, BigDecimal current) {
        if (previous == null || previous.compareTo(BigDecimal.ZERO) == 0) {
            return null;
        }
        return current.subtract(previous)
                .divide(previous, 4, RoundingMode.HALF_UP)
                .doubleValue() * 100;
    }
}
