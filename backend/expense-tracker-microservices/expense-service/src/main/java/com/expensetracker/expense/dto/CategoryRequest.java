package com.expensetracker.expense.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CategoryRequest(
        @NotBlank(message = "Category name is required")
        @Size(max = 40, message = "Keep the category name under 40 characters")
        String name,

        // Optional - defaults to a generic icon if left blank
        String icon
) {}
