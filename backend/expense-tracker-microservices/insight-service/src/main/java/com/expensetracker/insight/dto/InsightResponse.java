package com.expensetracker.insight.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record InsightResponse(
        LocalDate periodStart,
        LocalDate periodEnd,
        String summary,
        List<String> tips,
        Instant generatedAt
) {}
