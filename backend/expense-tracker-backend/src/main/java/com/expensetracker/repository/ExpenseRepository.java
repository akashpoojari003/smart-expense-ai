package com.expensetracker.repository;

import com.expensetracker.model.Expense;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;

public interface ExpenseRepository extends JpaRepository<Expense, Long> {

    Page<Expense> findByUserIdOrderByExpenseDateDesc(Long userId, Pageable pageable);

    @Query("SELECT e FROM Expense e WHERE e.user.id = :userId " +
           "AND e.expenseDate BETWEEN :start AND :end " +
           "ORDER BY e.expenseDate DESC")
    Page<Expense> findByUserIdAndDateRange(
            @Param("userId") Long userId,
            @Param("start") LocalDate start,
            @Param("end") LocalDate end,
            Pageable pageable);

    // Powers the "click a category on the dashboard -> see just those expenses" flow.
    // All filters are optional (pass null to skip) so this one query covers every
    // combination the expense list needs: all, by date range, by category, or both.
//    @Query("SELECT e FROM Expense e WHERE e.user.id = :userId " +
//           "AND (:categoryId IS NULL OR e.category.id = :categoryId) " +
//           "AND (:start IS NULL OR e.expenseDate >= :start) " +
//           "AND (:end IS NULL OR e.expenseDate <= :end) " +
//           "ORDER BY e.expenseDate DESC")
    @Query("""
            SELECT e
            FROM Expense e
            WHERE e.user.id = :userId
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

    // Ownership check used before update/delete so users can't touch others' expenses
    boolean existsByIdAndUserId(Long id, Long userId);

    @Query("SELECT COALESCE(SUM(e.amount), 0) FROM Expense e " +
           "WHERE e.user.id = :userId AND e.expenseDate BETWEEN :start AND :end")
    java.math.BigDecimal sumAmountByUserAndDateRange(
            @Param("userId") Long userId,
            @Param("start") LocalDate start,
            @Param("end") LocalDate end);

    @Query("SELECT e.category.id, e.category.name, e.category.icon, SUM(e.amount), COUNT(e) " +
           "FROM Expense e " +
           "WHERE e.user.id = :userId AND e.expenseDate BETWEEN :start AND :end " +
           "GROUP BY e.category.id, e.category.name, e.category.icon " +
           "ORDER BY SUM(e.amount) DESC")
    java.util.List<Object[]> sumAmountByCategoryForUserAndDateRange(
            @Param("userId") Long userId,
            @Param("start") LocalDate start,
            @Param("end") LocalDate end);

    long countByUserIdAndExpenseDateBetween(Long userId, LocalDate start, LocalDate end);
}
