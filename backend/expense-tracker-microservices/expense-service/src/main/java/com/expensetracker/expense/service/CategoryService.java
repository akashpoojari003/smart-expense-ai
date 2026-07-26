package com.expensetracker.expense.service;

import com.expensetracker.expense.dto.CategoryRequest;
import com.expensetracker.expense.model.Category;
import com.expensetracker.expense.repository.CategoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CategoryService {

    private final CategoryRepository categoryRepository;

    public List<Category> getAllCategories() {
        return categoryRepository.findAll();
    }

    @Transactional
    public Category createCategory(CategoryRequest request) {
        String trimmedName = request.name().trim();

        categoryRepository.findByNameIgnoreCase(trimmedName).ifPresent(existing -> {
            throw new IllegalArgumentException("A category named \"" + trimmedName + "\" already exists");
        });

        Category category = Category.builder()
                .name(trimmedName)
                .icon((request.icon() != null && !request.icon().isBlank()) ? request.icon().trim() : "\uD83C\uDFF7\uFE0F")
                .isDefault(false)
                .build();

        return categoryRepository.save(category);
    }
}
