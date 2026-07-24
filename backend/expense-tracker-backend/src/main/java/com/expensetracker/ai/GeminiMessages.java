package com.expensetracker.ai;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

public class GeminiMessages {

    public record Part(String text) {}

    public record Content(String role, List<Part> parts) {}

    public record SystemInstruction(List<Part> parts) {}

    // Gemini 3.x models "think" before answering by default, and those thinking tokens
    // count against maxOutputTokens - for a short structured-JSON task like this, that was
    // eating the whole budget and truncating the response mid-string. "minimal" is the
    // lowest level Gemini exposes; classification and short summaries don't need more.
    public record ThinkingConfig(String thinkingLevel) {}

    // responseMimeType "application/json" makes Gemini return valid JSON directly,
    // instead of us having to strip markdown fences from a text response.
    public record GenerationConfig(int maxOutputTokens, String responseMimeType, ThinkingConfig thinkingConfig) {}

    public record Request(
            SystemInstruction systemInstruction,
            List<Content> contents,
            GenerationConfig generationConfig
    ) {
        public static Request of(String systemPrompt, String userPrompt, int maxOutputTokens) {
            return new Request(
                    new SystemInstruction(List.of(new Part(systemPrompt))),
                    List.of(new Content("user", List.of(new Part(userPrompt)))),
                    new GenerationConfig(maxOutputTokens, "application/json", new ThinkingConfig("minimal"))
            );
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Candidate(Content content, String finishReason) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Response(List<Candidate> candidates) {

        /** Concatenates all text parts of the first candidate - there's usually just one part. */
        public String extractText() {
            if (candidates == null || candidates.isEmpty()) return "";
            Content content = candidates.get(0).content();
            if (content == null || content.parts() == null) return "";
            return content.parts().stream()
                    .map(Part::text)
                    .filter(t -> t != null)
                    .reduce("", String::concat);
        }

        /** True if the response was cut off before finishing - usually means maxOutputTokens was too low. */
        public boolean wasTruncated() {
            if (candidates == null || candidates.isEmpty()) return false;
            return "MAX_TOKENS".equals(candidates.get(0).finishReason());
        }
    }
}
