package com.expensetracker.service;

import com.expensetracker.ai.InsightContent;
import com.expensetracker.ai.InsightsAiService;
import com.expensetracker.dto.DashboardSummaryResponse;
import com.expensetracker.dto.InsightResponse;
import com.expensetracker.model.Insight;
import com.expensetracker.model.User;
import com.expensetracker.repository.InsightRepository;
import com.expensetracker.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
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
    private final UserRepository userRepository;
    private final DashboardService dashboardService;
    private final InsightsAiService insightsAiService;
    private final ObjectMapper objectMapper;
    private final long cacheValidityHours;

    public InsightService(
            InsightRepository insightRepository,
            UserRepository userRepository,
            DashboardService dashboardService,
            InsightsAiService insightsAiService,
            ObjectMapper objectMapper,
            @Value("${app.ai.gemini.insights-cache-validity-hours}") long cacheValidityHours) {
        this.insightRepository = insightRepository;
        this.userRepository = userRepository;
        this.dashboardService = dashboardService;
        this.insightsAiService = insightsAiService;
        this.objectMapper = objectMapper;
        this.cacheValidityHours = cacheValidityHours;
    }

    /** Most recent insight for the user, regardless of period. Returns empty if none exist yet. */
    public Optional<InsightResponse> getLatest(String userEmail) {
        User user = getUserByEmail(userEmail);
        return insightRepository.findFirstByUserIdOrderByGeneratedAtDesc(user.getId())
                .map(this::toResponse);
    }

    /**
     * Generates (or returns a cached) insight for the given month.
     * A fresh cached insight (younger than the configured validity window) is returned as-is
     * unless forceRegenerate is true - this keeps a "regenerate" button from being usable to
     * spam the API on someone else's dime.
     */
    @Transactional
    public InsightResponse generate(String userEmail, YearMonth month, boolean forceRegenerate) {
        User user = getUserByEmail(userEmail);
        var periodStart = month.atDay(1);
        var periodEnd = month.atEndOfMonth();

        if (!forceRegenerate) {
            Optional<Insight> cached = insightRepository
                    .findFirstByUserIdAndPeriodStartAndPeriodEndOrderByGeneratedAtDesc(
                            user.getId(), periodStart, periodEnd);

            if (cached.isPresent() && isFresh(cached.get())) {
                return toResponse(cached.get());
            }
        }

        DashboardSummaryResponse summary = dashboardService.getMonthlySummary(userEmail, month);

        if (summary.totalExpenseCount() == 0) {
            throw new IllegalArgumentException("No expenses recorded for this period yet - nothing to summarize.");
        }

        InsightContent content = insightsAiService.generate(summary);
        if (content == null) {
            throw new IllegalStateException(
                    "Could not generate insights right now. Check that GEMINI_API_KEY is set and try again.");
        }

        Insight insight = Insight.builder()
                .user(user)
                .periodStart(periodStart)
                .periodEnd(periodEnd)
                .insightJson(toJson(content))
                .build();

        Insight saved = insightRepository.save(insight);
        return toResponse(saved);
    }

    private boolean isFresh(Insight insight) {
        Duration age = Duration.between(insight.getGeneratedAt(), Instant.now());
        return age.toHours() < cacheValidityHours;
    }

    private String toJson(InsightContent content) {
        try {
            return objectMapper.writeValueAsString(content);
        } catch (Exception e) {
            // InsightContent is a simple record of a String and a List<String> - this should never happen.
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

    private User getUserByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
    }
}
