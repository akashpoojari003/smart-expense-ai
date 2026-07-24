package com.expensetracker.service;

import com.expensetracker.dto.CategoryBreakdown;
import com.expensetracker.dto.DashboardSummaryResponse;
import com.expensetracker.model.User;
import com.expensetracker.repository.ExpenseRepository;
import com.expensetracker.repository.UserRepository;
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
    private final UserRepository userRepository;

    public DashboardSummaryResponse getMonthlySummary(String userEmail, YearMonth month) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        LocalDate start = month.atDay(1);
        LocalDate end = month.atEndOfMonth();

        BigDecimal total = expenseRepository.sumAmountByUserAndDateRange(user.getId(), start, end);
        long count = expenseRepository.countByUserIdAndExpenseDateBetween(user.getId(), start, end);

        YearMonth previousMonth = month.minusMonths(1);
        BigDecimal previousTotal = expenseRepository.sumAmountByUserAndDateRange(
                user.getId(), previousMonth.atDay(1), previousMonth.atEndOfMonth());

        Double percentChange = calculatePercentChange(previousTotal, total);

        List<CategoryBreakdown> breakdown = expenseRepository
                .sumAmountByCategoryForUserAndDateRange(user.getId(), start, end)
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

        // categoryId/name/icon can be null when an expense has no category assigned yet
        return new CategoryBreakdown(
                categoryId,
                categoryName != null ? categoryName : "Uncategorized",
                categoryIcon != null ? categoryIcon : "❔",
                amount,
                percentage,
                expenseCount
        );
    }

    private Double calculatePercentChange(BigDecimal previous, BigDecimal current) {
        if (previous == null || previous.compareTo(BigDecimal.ZERO) == 0) {
            return null; // no meaningful comparison possible
        }
        return current.subtract(previous)
                .divide(previous, 4, RoundingMode.HALF_UP)
                .doubleValue() * 100;
    }
}
