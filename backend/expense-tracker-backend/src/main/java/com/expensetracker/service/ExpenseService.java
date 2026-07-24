package com.expensetracker.service;

import com.expensetracker.ai.AiCategorizationService;
import com.expensetracker.ai.CategorySuggestion;
import com.expensetracker.dto.ExpenseRequest;
import com.expensetracker.dto.ExpenseResponse;
import com.expensetracker.model.Category;
import com.expensetracker.model.Expense;
import com.expensetracker.model.User;
import com.expensetracker.repository.CategoryRepository;
import com.expensetracker.repository.ExpenseRepository;
import com.expensetracker.repository.UserRepository;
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
    private final UserRepository userRepository;
    private final AiCategorizationService aiCategorizationService;

    @Transactional
    public ExpenseResponse createExpense(String userEmail, ExpenseRequest request) {
        User user = getUserByEmail(userEmail);

        Expense expense = Expense.builder()
                .user(user)
                .amount(request.amount())
                .description(request.description())
                .paymentMethod(request.paymentMethod())
                .expenseDate(request.expenseDate())
                .build();

        if (request.categoryId() != null) {
            // User picked a category explicitly - respect it, no AI involved.
            expense.setCategory(resolveCategory(request.categoryId()));
        } else {
            // No category given - let AI take a shot at it. Never blocks save on failure.
            applyAiCategorization(expense);
        }

        return toResponse(expenseRepository.save(expense));
    }

    /**
     * Re-runs AI categorization on an existing expense. Useful for entries that were
     * saved uncategorized, or to re-categorize after the category list has changed.
     */
    @Transactional
    public ExpenseResponse recategorize(String userEmail, Long expenseId) {
        User user = getUserByEmail(userEmail);
        Expense expense = expenseRepository.findById(expenseId)
                .orElseThrow(() -> new IllegalArgumentException("Expense not found"));

        assertOwnership(expense, user.getId());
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
            String userEmail, Long categoryId, LocalDate start, LocalDate end, Pageable pageable) {
        User user = getUserByEmail(userEmail);
        Page<Expense> expenses = expenseRepository.search(user.getId(), categoryId, start, end, pageable);
        return expenses.map(this::toResponse);
    }

    @Transactional
    public ExpenseResponse updateExpense(String userEmail, Long expenseId, ExpenseRequest request) {
        User user = getUserByEmail(userEmail);
        Expense expense = expenseRepository.findById(expenseId)
                .orElseThrow(() -> new IllegalArgumentException("Expense not found"));

        assertOwnership(expense, user.getId());

        Category category = resolveCategory(request.categoryId());

        expense.setAmount(request.amount());
        expense.setDescription(request.description());
        expense.setCategory(category);
        expense.setPaymentMethod(request.paymentMethod());
        expense.setExpenseDate(request.expenseDate());

        return toResponse(expenseRepository.save(expense));
    }

    @Transactional
    public void deleteExpense(String userEmail, Long expenseId) {
        User user = getUserByEmail(userEmail);
        Expense expense = expenseRepository.findById(expenseId)
                .orElseThrow(() -> new IllegalArgumentException("Expense not found"));

        assertOwnership(expense, user.getId());
        expenseRepository.delete(expense);
    }

    private void assertOwnership(Expense expense, Long userId) {
        if (!expense.getUser().getId().equals(userId)) {
            throw new AccessDeniedException("You do not have permission to modify this expense");
        }
    }

    private Category resolveCategory(Long categoryId) {
        if (categoryId == null) {
            return null; // left for AI auto-categorization in Week 3
        }
        return categoryRepository.findById(categoryId)
                .orElseThrow(() -> new IllegalArgumentException("Category not found"));
    }

    private User getUserByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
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
