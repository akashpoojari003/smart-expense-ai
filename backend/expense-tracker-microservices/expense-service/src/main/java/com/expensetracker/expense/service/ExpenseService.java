package com.expensetracker.expense.service;

import com.expensetracker.expense.ai.AiCategorizationService;
import com.expensetracker.expense.ai.CategorySuggestion;
import com.expensetracker.expense.dto.ExpenseRequest;
import com.expensetracker.expense.dto.ExpenseResponse;
import com.expensetracker.expense.model.Category;
import com.expensetracker.expense.model.Expense;
import com.expensetracker.expense.repository.CategoryRepository;
import com.expensetracker.expense.repository.ExpenseRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class ExpenseService {

    private final ExpenseRepository expenseRepository;
    private final CategoryRepository categoryRepository;
    private final AiCategorizationService aiCategorizationService;

    @Transactional
    public ExpenseResponse createExpense(Long userId, ExpenseRequest request) {
        Expense expense = Expense.builder()
                .userId(userId)
                .amount(request.amount())
                .description(request.description())
                .paymentMethod(request.paymentMethod())
                .expenseDate(request.expenseDate())
                .build();

        if (request.categoryId() != null) {
            expense.setCategory(resolveCategory(request.categoryId()));
        } else {
            applyAiCategorization(expense);
        }

        return toResponse(expenseRepository.save(expense));
    }

    @Transactional
    public ExpenseResponse recategorize(Long userId, Long expenseId) {
        Expense expense = expenseRepository.findById(expenseId)
                .orElseThrow(() -> new IllegalArgumentException("Expense not found"));

        assertOwnership(expense, userId);
        applyAiCategorization(expense);

        return toResponse(expenseRepository.save(expense));
    }

    private void applyAiCategorization(Expense expense) {
        List<String> categoryNames = categoryRepository.findAll().stream().map(Category::getName).toList();
        if (categoryNames.isEmpty()) {
            return;
        }

        CategorySuggestion suggestion = aiCategorizationService.categorize(expense.getDescription(), categoryNames);
        if (suggestion == null) {
            log.debug("AI categorization unavailable for expense description '{}'", expense.getDescription());
            return;
        }

        categoryRepository.findByNameIgnoreCase(suggestion.categoryName()).ifPresentOrElse(
                category -> {
                    expense.setCategory(category);
                    expense.setAiConfidenceScore(suggestion.confidence());
                },
                () -> log.warn("AI suggested unknown category '{}', leaving expense uncategorized",
                        suggestion.categoryName())
        );
    }

    public Page<ExpenseResponse> getExpenses(
            Long userId, Long categoryId, LocalDate start, LocalDate end, Pageable pageable) {
        Page<Expense> expenses = expenseRepository.search(userId, categoryId, start, end, pageable);
        return expenses.map(this::toResponse);
    }

    @Transactional
    public ExpenseResponse updateExpense(Long userId, Long expenseId, ExpenseRequest request) {
        Expense expense = expenseRepository.findById(expenseId)
                .orElseThrow(() -> new IllegalArgumentException("Expense not found"));

        assertOwnership(expense, userId);

        Category category = resolveCategory(request.categoryId());

        expense.setAmount(request.amount());
        expense.setDescription(request.description());
        expense.setCategory(category);
        expense.setPaymentMethod(request.paymentMethod());
        expense.setExpenseDate(request.expenseDate());

        return toResponse(expenseRepository.save(expense));
    }

    @Transactional
    public void deleteExpense(Long userId, Long expenseId) {
        Expense expense = expenseRepository.findById(expenseId)
                .orElseThrow(() -> new IllegalArgumentException("Expense not found"));

        assertOwnership(expense, userId);
        expenseRepository.delete(expense);
    }

    private void assertOwnership(Expense expense, Long userId) {
        if (!expense.getUserId().equals(userId)) {
            throw new AccessDeniedException("You do not have permission to modify this expense");
        }
    }

    private Category resolveCategory(Long categoryId) {
        if (categoryId == null) {
            return null;
        }
        return categoryRepository.findById(categoryId)
                .orElseThrow(() -> new IllegalArgumentException("Category not found"));
    }

    private ExpenseResponse toResponse(Expense e) {
        Category c = e.getCategory();
        return new ExpenseResponse(
                e.getId(),
                e.getAmount(),
                e.getDescription(),
                c != null ? c.getId() : null,
                c != null ? c.getName() : null,
                c != null ? c.getIcon() : null,
                e.getAiConfidenceScore(),
                e.getPaymentMethod(),
                e.getExpenseDate(),
                e.getCreatedAt(),
                e.getUpdatedAt()
        );
    }
}
