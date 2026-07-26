package com.expensetracker.expense.ai;

public record CategorySuggestion(
        String categoryName,
        double confidence,
        boolean fromCache
) {}
