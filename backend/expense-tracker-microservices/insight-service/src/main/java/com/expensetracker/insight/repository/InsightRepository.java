package com.expensetracker.insight.repository;

import com.expensetracker.insight.model.Insight;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Optional;

public interface InsightRepository extends JpaRepository<Insight, Long> {

    Optional<Insight> findFirstByUserIdOrderByGeneratedAtDesc(Long userId);

    Optional<Insight> findFirstByUserIdAndPeriodStartAndPeriodEndOrderByGeneratedAtDesc(
            Long userId, LocalDate periodStart, LocalDate periodEnd);
}
