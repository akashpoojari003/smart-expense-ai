package com.expensetracker.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Categorizes an expense description using the Gemini API, with a Redis cache in front
 * of it so repeat merchants (e.g. "Zomato", "Uber") don't hit the API - or the bill - twice.
 *
 * Flow: normalize description -> check cache -> on miss, call Gemini -> cache high-confidence
 * results -> return suggestion. Never throws; a failure here should not block expense creation.
 */
@Service
@Slf4j
public class AiCategorizationService {

    private static final String CACHE_PREFIX = "categorize:";
    private static final Pattern DIGITS_AND_PUNCTUATION = Pattern.compile("[0-9.,#/\\-]+");
    private static final Pattern EXTRA_WHITESPACE = Pattern.compile("\\s+");

    private final RestClient geminiRestClient;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    private final String model;
    private final double cacheConfidenceThreshold;
    private final Duration cacheTtl;

    public AiCategorizationService(
            RestClient geminiRestClient,
            StringRedisTemplate redisTemplate,
            ObjectMapper objectMapper,
            @Value("${app.ai.gemini.model}") String model,
            @Value("${app.ai.gemini.cache-confidence-threshold}") double cacheConfidenceThreshold,
            @Value("${app.ai.gemini.cache-ttl-days}") long cacheTtlDays) {
        this.geminiRestClient = geminiRestClient;
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
        this.model = model;
        this.cacheConfidenceThreshold = cacheConfidenceThreshold;
        this.cacheTtl = Duration.ofDays(cacheTtlDays);
    }

    /**
     * @param description free-text expense description, e.g. "Zomato order 450"
     * @param validCategoryNames the categories the model is allowed to choose from
     * @return a suggestion, or null if categorization couldn't be determined (cache miss + API failure)
     */
    public CategorySuggestion categorize(String description, List<String> validCategoryNames) {
        String cacheKey = buildCacheKey(description);

        String cached = safeCacheGet(cacheKey);
        if (cached != null) {
            log.debug("Categorization cache hit for key '{}' -> {}", cacheKey, cached);
            return new CategorySuggestion(cached, 1.0, true);
        }

        CategorySuggestion suggestion = callGemini(description, validCategoryNames);
        if (suggestion == null) {
            return null;
        }

        if (suggestion.confidence() >= cacheConfidenceThreshold) {
            safeCacheSet(cacheKey, suggestion.categoryName());
        }

        return suggestion;
    }

    private CategorySuggestion callGemini(String description, List<String> validCategoryNames) {
        String systemPrompt = """
                You are an expense categorization assistant for a personal finance app.
                Given an expense description, choose the single best-fitting category from
                the provided list. Respond with ONLY a JSON object, no other text, no markdown
                fences, in exactly this shape:
                {"category": "<one of the provided category names, exactly as given>", "confidence": <number between 0 and 1>}
                If nothing fits well, choose "Other" with a lower confidence score.
                """;

        String userPrompt = "Expense description: \"%s\"\nValid categories: %s"
                .formatted(description, String.join(", ", validCategoryNames));

        var request = GeminiMessages.Request.of(systemPrompt, userPrompt, 400);

        try {
            GeminiMessages.Response response = geminiRestClient.post()
                    .uri("/{model}:generateContent", model)
                    .body(request)
                    .retrieve()
                    .body(GeminiMessages.Response.class);

            if (response == null) {
                log.warn("Gemini API returned an empty response for categorization");
                return null;
            }
            if (response.wasTruncated()) {
                log.warn("Gemini response was truncated (hit maxOutputTokens) during categorization");
                return null;
            }

            return parseSuggestion(response.extractText());
        } catch (Exception e) {
            // Categorization failing should never block the user from saving their expense.
            log.warn("Categorization call failed, leaving expense uncategorized: {}", e.getMessage());
            return null;
        }
    }

    private CategorySuggestion parseSuggestion(String rawText) {
        try {
            String cleaned = rawText.trim()
                    .replaceAll("^```json", "")
                    .replaceAll("^```", "")
                    .replaceAll("```$", "")
                    .trim();

            var node = objectMapper.readTree(cleaned);
            String category = node.get("category").asText();
            double confidence = node.get("confidence").asDouble();
            return new CategorySuggestion(category, confidence, false);
        } catch (Exception e) {
            log.warn("Could not parse categorization response '{}': {}", rawText, e.getMessage());
            return null;
        }
    }

    /** Normalizes "Zomato order 450" and "Zomato Order #4501" to the same cache key. */
    private String buildCacheKey(String description) {
        String normalized = description.toLowerCase().trim();
        normalized = DIGITS_AND_PUNCTUATION.matcher(normalized).replaceAll(" ");
        normalized = EXTRA_WHITESPACE.matcher(normalized).replaceAll(" ").trim();
        return CACHE_PREFIX + normalized;
    }

    private String safeCacheGet(String key) {
        try {
            return redisTemplate.opsForValue().get(key);
        } catch (Exception e) {
            log.warn("Redis unavailable for categorization cache read: {}", e.getMessage());
            return null;
        }
    }

    private void safeCacheSet(String key, String value) {
        try {
            redisTemplate.opsForValue().set(key, value, cacheTtl);
        } catch (Exception e) {
            log.warn("Redis unavailable for categorization cache write: {}", e.getMessage());
        }
    }
}
