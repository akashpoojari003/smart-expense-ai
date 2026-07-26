package com.expensetracker.insight.ai;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

public class GeminiMessages {

    public record Part(String text) {}

    public record Content(String role, List<Part> parts) {}

    public record SystemInstruction(List<Part> parts) {}

    public record ThinkingConfig(String thinkingLevel) {}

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

        public String extractText() {
            if (candidates == null || candidates.isEmpty()) return "";
            Content content = candidates.get(0).content();
            if (content == null || content.parts() == null) return "";
            return content.parts().stream()
                    .map(Part::text)
                    .filter(t -> t != null)
                    .reduce("", String::concat);
        }

        public boolean wasTruncated() {
            if (candidates == null || candidates.isEmpty()) return false;
            return "MAX_TOKENS".equals(candidates.get(0).finishReason());
        }
    }
}
