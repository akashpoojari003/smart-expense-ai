package com.expensetracker.insight.service;

import com.expensetracker.insight.ai.InsightContent;
import com.expensetracker.insight.ai.InsightsAiService;
import com.expensetracker.insight.client.ExpenseServiceClient;
import com.expensetracker.insight.dto.DashboardSummaryResponse;
import com.expensetracker.insight.dto.InsightResponse;
import com.expensetracker.insight.model.Insight;
import com.expensetracker.insight.repository.InsightRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@Slf4j
public class InsightService {

    private final InsightRepository insightRepository;
    private final ExpenseServiceClient expenseServiceClient;
    private final InsightsAiService insightsAiService;
    private final ObjectMapper objectMapper;
    private final CircuitBreakerFactory<?, ?> circuitBreakerFactory;
    private final long cacheValidityHours;

    public InsightService(
            InsightRepository insightRepository,
            ExpenseServiceClient expenseServiceClient,
            InsightsAiService insightsAiService,
            ObjectMapper objectMapper,
            CircuitBreakerFactory<?, ?> circuitBreakerFactory,
            @Value("${app.ai.gemini.insights-cache-validity-hours}") long cacheValidityHours) {
        this.insightRepository = insightRepository;
        this.expenseServiceClient = expenseServiceClient;
        this.insightsAiService = insightsAiService;
        this.objectMapper = objectMapper;
        this.circuitBreakerFactory = circuitBreakerFactory;
        this.cacheValidityHours = cacheValidityHours;
    }

    /** Most recent insight for the user, regardless of period. Returns empty if none exist yet. */
    public Optional<InsightResponse> getLatest(Long userId) {
        return insightRepository.findFirstByUserIdOrderByGeneratedAtDesc(userId)
                .map(this::toResponse);
    }

    /**
     * Generates (or returns a cached) insight for the given month. A fresh cached insight
     * (younger than the configured validity window) is returned as-is unless forceRegenerate
     * is true - this keeps a "regenerate" button from being usable to spam the API on
     * someone else's dime.
     */
    @Transactional
    public InsightResponse generate(Long userId, YearMonth month, boolean forceRegenerate) {
        var periodStart = month.atDay(1);
        var periodEnd = month.atEndOfMonth();

        if (!forceRegenerate) {
            Optional<Insight> cached = insightRepository
                    .findFirstByUserIdAndPeriodStartAndPeriodEndOrderByGeneratedAtDesc(
                            userId, periodStart, periodEnd);

            if (cached.isPresent() && isFresh(cached.get())) {
                return toResponse(cached.get());
            }
        }

        // Cross-service call: expense-service owns the raw expense data and does the
        // aggregation math; insight-service only turns the result into prose. Routed through
        // a circuit breaker so a struggling/unreachable expense-service fails fast (and stops
        // being hammered) instead of piling up hung requests here.
        //
        // Resilience4j's blocking run() pairs the breaker with a TimeLimiter, which executes
        // the supplier on a separate worker thread - SecurityContextHolder (ThreadLocal-based)
        // is therefore empty there by default. FeignHeaderConfig reads it to forward X-User-Id
        // to expense-service, so without this the call goes out unauthenticated and gets a 403.
        // We capture the context on this (the request) thread and restore it on the worker thread.
        SecurityContext callerSecurityContext = SecurityContextHolder.getContext();
        DashboardSummaryResponse summary = circuitBreakerFactory.create("expenseService")
                .run(() -> {
                    SecurityContextHolder.setContext(callerSecurityContext);
                    try {
                        return expenseServiceClient.getMonthlySummary(month);
                    } finally {
                        SecurityContextHolder.clearContext();
                    }
                }, this::handleExpenseServiceFailure);

        if (summary.totalExpenseCount() == 0) {
            throw new IllegalArgumentException("No expenses recorded for this period yet - nothing to summarize.");
        }

        InsightContent content = insightsAiService.generate(summary);
        if (content == null) {
            throw new IllegalStateException(
                    "Could not generate insights right now. Check that GEMINI_API_KEY is set and try again.");
        }

        Insight insight = Insight.builder()
                .userId(userId)
                .periodStart(periodStart)
                .periodEnd(periodEnd)
                .insightJson(toJson(content))
                .build();

        Insight saved = insightRepository.save(insight);
        return toResponse(saved);
    }

    /**
     * Invoked by the circuit breaker whenever the call to expense-service fails, times out,
     * or the circuit is currently open. We can't fabricate someone's spending data, so unlike
     * a typical fallback this always surfaces a clear "unavailable" error rather than
     * degrading silently to a partial or stale response.
     */
    private DashboardSummaryResponse handleExpenseServiceFailure(Throwable throwable) {
        log.warn("expense-service call unavailable (circuit breaker fallback): {}", throwable.toString());
        throw new IllegalStateException(
                "Expense data is temporarily unavailable - please try generating this insight again shortly.",
                throwable);
    }

    private boolean isFresh(Insight insight) {
        Duration age = Duration.between(insight.getGeneratedAt(), Instant.now());
        return age.toHours() < cacheValidityHours;
    }

    private String toJson(InsightContent content) {
        try {
            return objectMapper.writeValueAsString(content);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to serialize insight content", e);
        }
    }

    private InsightResponse toResponse(Insight insight) {
        try {
            JsonNode node = objectMapper.readTree(insight.getInsightJson());
            String summary = node.get("summary").asText();
            List<String> tips = new ArrayList<>();
            node.get("tips").forEach(tip -> tips.add(tip.asText()));

            return new InsightResponse(
                    insight.getPeriodStart(),
                    insight.getPeriodEnd(),
                    summary,
                    tips,
                    insight.getGeneratedAt()
            );
        } catch (Exception e) {
            log.error("Corrupted insight_json for insight id {}", insight.getId(), e);
            throw new IllegalStateException("Could not read stored insight");
        }
    }
}
