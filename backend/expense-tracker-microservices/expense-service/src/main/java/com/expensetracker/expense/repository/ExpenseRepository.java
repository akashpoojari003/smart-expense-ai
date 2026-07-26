package com.expensetracker.expense.repository;

import com.expensetracker.expense.model.Expense;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface ExpenseRepository extends JpaRepository<Expense, Long> {

    Page<Expense> findByUserIdOrderByExpenseDateDesc(Long userId, Pageable pageable);

    // Powers the "click a category on the dashboard -> see just those expenses" flow.
    // All filters are optional (pass null to skip) so this one query covers every
    // combination the expense list needs: all, by date range, by category, or both.
    @Query("""
            SELECT e
            FROM Expense e
            WHERE e.userId = :userId
            AND (CAST(:categoryId AS long) IS NULL OR e.category.id = :categoryId)
            AND (CAST(:start AS date) IS NULL OR e.expenseDate >= :start)
            AND (CAST(:end AS date) IS NULL OR e.expenseDate <= :end)
            ORDER BY e.expenseDate DESC""")
    Page<Expense> search(
            @Param("userId") Long userId,
            @Param("categoryId") Long categoryId,
            @Param("start") LocalDate start,
            @Param("end") LocalDate end,
            Pageable pageable);

    @Query("SELECT COALESCE(SUM(e.amount), 0) FROM Expense e " +
           "WHERE e.userId = :userId AND e.expenseDate BETWEEN :start AND :end")
    BigDecimal sumAmountByUserAndDateRange(
            @Param("userId") Long userId,
            @Param("start") LocalDate start,
            @Param("end") LocalDate end);

    @Query("SELECT e.category.id, e.category.name, e.category.icon, SUM(e.amount), COUNT(e) " +
           "FROM Expense e " +
           "WHERE e.userId = :userId AND e.expenseDate BETWEEN :start AND :end " +
           "GROUP BY e.category.id, e.category.name, e.category.icon " +
           "ORDER BY SUM(e.amount) DESC")
    List<Object[]> sumAmountByCategoryForUserAndDateRange(
            @Param("userId") Long userId,
            @Param("start") LocalDate start,
            @Param("end") LocalDate end);

    long countByUserIdAndExpenseDateBetween(Long userId, LocalDate start, LocalDate end);
}
