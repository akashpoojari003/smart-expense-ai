package com.expensetracker.insight.ai;

import com.expensetracker.insight.dto.DashboardSummaryResponse;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.List;

/**
 * Turns a month's worth of already-computed spending numbers (fetched from expense-service)
 * into a short, human-readable summary and a handful of actionable tips. Deliberately does
 * NOT ask the model to do arithmetic - all totals/percentages come pre-computed from
 * expense-service's DashboardService; the model's job is just to explain them well.
 */
@Service
@Slf4j
public class InsightsAiService {

    private final RestClient geminiRestClient;
    private final ObjectMapper objectMapper;
    private final String model;

    public InsightsAiService(
            RestClient geminiRestClient,
            ObjectMapper objectMapper,
            @Value("${app.ai.gemini.model}") String model) {
        this.geminiRestClient = geminiRestClient;
        this.objectMapper = objectMapper;
        this.model = model;
    }

    public InsightContent generate(DashboardSummaryResponse summary) {
        String userPrompt;
        try {
            userPrompt = buildPrompt(summary);
        } catch (Exception e) {
            log.warn("Could not build insight prompt: {}", e.getMessage());
            return null;
        }

        InsightContent content = callGemini(userPrompt, 2000);
        if (content != null) {
            return content;
        }

        log.info("Retrying insight generation with a larger token budget");
        return callGemini(userPrompt, 4000);
    }

    private InsightContent callGemini(String userPrompt, int maxOutputTokens) {
        try {
            var request = GeminiMessages.Request.of(SYSTEM_PROMPT, userPrompt, maxOutputTokens);

            GeminiMessages.Response response = geminiRestClient.post()
                    .uri("/{model}:generateContent", model)
                    .body(request)
                    .retrieve()
                    .body(GeminiMessages.Response.class);

            if (response == null) {
                log.warn("Gemini API returned an empty response for insight generation");
                return null;
            }
            if (response.wasTruncated()) {
                log.warn("Gemini response was truncated (hit maxOutputTokens={}) during insight generation",
                        maxOutputTokens);
                return null;
            }

            return parseInsight(response.extractText());
        } catch (Exception e) {
            log.warn("Insight generation failed: {}", e.getMessage());
            return null;
        }
    }

    private static final String SYSTEM_PROMPT = """
            You are a personal finance assistant inside an expense tracking app. You will be
            given a JSON summary of a user's spending for one month, already aggregated -
            do not attempt any arithmetic yourself, just interpret the numbers you're given.

            Respond with ONLY a JSON object, no other text, no markdown fences, in exactly
            this shape:
            {"summary": "<one short sentence, plain language overview of the month>", "tips": ["<tip 1>", "<tip 2>", "<tip 3>"]}

            Strict length rules - stay well within these, responses that run long get cut off
            before they can be shown to the user, which is worse than a shorter one:
            - "summary" must be under 15 words.
            - Each tip must be under 15 words.
            - The entire response, including punctuation, must be under 120 words total.

            Other rules for tips:
            - Specific and actionable, not generic advice.
            - Use ₹ (rupee symbol) not Dollar symbol for showing expense in recommendation.
            - Reference actual numbers or category names from the data only where it fits within the word limit.
            - Do not moralize, lecture, or use alarming language - keep the tone practical and encouraging.
            - If spending looks reasonable or improved, it's fine for a tip to be positive reinforcement
              rather than a change to make.
            - Never invent numbers that were not present in the input.
            """;

    private String buildPrompt(DashboardSummaryResponse summary) throws Exception {
        String summaryJson = objectMapper.writeValueAsString(summary);
        return "Monthly spending summary:\n" + summaryJson;
    }

    private InsightContent parseInsight(String rawText) {
        try {
            String cleaned = rawText.trim()
                    .replaceAll("^```json", "")
                    .replaceAll("^```", "")
                    .replaceAll("```$", "")
                    .trim();

            JsonNode node = objectMapper.readTree(cleaned);
            String summary = node.get("summary").asText();

            List<String> tips = new ArrayList<>();
            node.get("tips").forEach(tip -> tips.add(tip.asText()));

            return new InsightContent(summary, tips);
        } catch (Exception e) {
            log.warn("Could not parse insight response '{}': {}", rawText, e.getMessage());
            return null;
        }
    }
}
