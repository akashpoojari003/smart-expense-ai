package com.expensetracker.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

@Configuration
public class GeminiConfig {

    @Bean
    public RestClient geminiRestClient(
            @Value("${app.ai.gemini.base-url}") String baseUrl,
            @Value("${app.ai.gemini.api-key}") String apiKey) {

        return RestClient.builder()
                .baseUrl(baseUrl)
                // Gemini accepts the key as this header, which keeps it out of URLs/logs
                // (the alternative is a ?key= query param, which we avoid on purpose).
                .defaultHeader("x-goog-api-key", apiKey)
                .defaultHeader("content-type", MediaType.APPLICATION_JSON_VALUE)
                .build();
    }
}
