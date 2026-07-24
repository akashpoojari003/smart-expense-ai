package com.expensetracker.ai;

public record CategorySuggestion(
        String categoryName,
        double confidence,
        boolean fromCache
) {}
