package com.synapsegraph.ai.client;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

@Component
@ConditionalOnProperty(name = "ai.provider", havingValue = "openai")
public class OpenAiLlmClient implements LlmClient {

    private static final Logger log = LoggerFactory.getLogger(OpenAiLlmClient.class);
    private static final String CHAT_COMPLETIONS_PATH = "/v1/chat/completions";
    private static final String MODELS_PATH = "/v1/models";

    private final RestClient openaiRestClient;
    private final String model;
    private final String apiKey;

    public OpenAiLlmClient(
            @Qualifier("openaiRestClient") RestClient openaiRestClient,
            @Value("${ai.openai.model:gpt-4o}") String model,
            @Value("${ai.openai.api-key:}") String apiKey
    ) {
        this.openaiRestClient = openaiRestClient;
        this.model = model;
        this.apiKey = apiKey;
    }

    @Override
    @CircuitBreaker(name = "llm")
    @Retry(name = "llm")
    public LlmResponse complete(LlmRequest request) {
        Instant start = Instant.now();
        log.debug("Calling OpenAI LLM with model '{}', maxTokens={}", model, request.maxTokens());

        Map<String, Object> requestBody = buildRequestBody(request);

        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> response = openaiRestClient.post()
                    .uri(CHAT_COMPLETIONS_PATH)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(requestBody)
                    .retrieve()
                    .body(Map.class);

            long durationMs = Duration.between(start, Instant.now()).toMillis();

            if (response == null) {
                log.warn("OpenAI response is null");
                return LlmResponse.empty(getProviderName());
            }

            String content = extractContent(response);
            int tokensUsed = extractTokensUsed(response);

            log.info("OpenAI LLM call completed: tokensUsed={}, durationMs={}", tokensUsed, durationMs);
            return new LlmResponse(content, getProviderName(), tokensUsed, durationMs);
        } catch (Exception e) {
            long durationMs = Duration.between(start, Instant.now()).toMillis();
            log.error("OpenAI LLM call failed after {}ms: {}", durationMs, e.getMessage());
            throw e;
        }
    }

    @Override
    public CompletableFuture<LlmResponse> completeAsync(LlmRequest request) {
        return CompletableFuture.supplyAsync(() -> complete(request));
    }

    @Override
    public boolean isAvailable() {
        if (apiKey == null || apiKey.isBlank()) {
            log.warn("OpenAI API key not configured");
            return false;
        }
        try {
            openaiRestClient.get()
                    .uri(MODELS_PATH)
                    .retrieve()
                    .toBodilessEntity();
            log.debug("OpenAI is available");
            return true;
        } catch (Exception e) {
            log.warn("OpenAI is not available: {}", e.getMessage());
            return false;
        }
    }

    @Override
    public String getProviderName() {
        return "openai";
    }

    private Map<String, Object> buildRequestBody(LlmRequest request) {
        List<Map<String, String>> messages = new ArrayList<>();

        if (request.systemPrompt() != null && !request.systemPrompt().isBlank()) {
            messages.add(Map.of("role", "system", "content", request.systemPrompt()));
        }
        messages.add(Map.of("role", "user", "content", request.prompt()));

        return Map.of(
                "model", model,
                "messages", messages,
                "max_tokens", request.maxTokens(),
                "temperature", request.temperature()
        );
    }

    @SuppressWarnings("unchecked")
    private String extractContent(Map<String, Object> response) {
        try {
            List<Map<String, Object>> choices = (List<Map<String, Object>>) response.get("choices");
            if (choices == null || choices.isEmpty()) {
                log.warn("OpenAI response has no choices");
                return "";
            }
            Map<String, Object> message = (Map<String, Object>) choices.get(0).get("message");
            if (message == null) {
                log.warn("OpenAI response choice has no message");
                return "";
            }
            return String.valueOf(message.getOrDefault("content", ""));
        } catch (Exception e) {
            log.warn("Failed to extract content from OpenAI response: {}", e.getMessage());
            return "";
        }
    }

    @SuppressWarnings("unchecked")
    private int extractTokensUsed(Map<String, Object> response) {
        try {
            Map<String, Object> usage = (Map<String, Object>) response.get("usage");
            if (usage == null) {
                return 0;
            }
            Object totalTokens = usage.get("total_tokens");
            if (totalTokens instanceof Number) {
                return ((Number) totalTokens).intValue();
            }
            return 0;
        } catch (Exception e) {
            log.debug("Failed to extract tokens used from OpenAI response: {}", e.getMessage());
            return 0;
        }
    }
}
