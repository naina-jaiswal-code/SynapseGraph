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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

@Component
@ConditionalOnProperty(name = "ai.provider", havingValue = "anthropic")
public class AnthropicLlmClient implements LlmClient {

    private static final Logger log = LoggerFactory.getLogger(AnthropicLlmClient.class);
    private static final String MESSAGES_PATH = "/v1/messages";

    private final RestClient anthropicRestClient;
    private final String model;
    private final String apiKey;

    public AnthropicLlmClient(
            @Qualifier("anthropicRestClient") RestClient anthropicRestClient,
            @Value("${ai.anthropic.model:claude-sonnet-4-20250514}") String model,
            @Value("${ai.anthropic.api-key:}") String apiKey
    ) {
        this.anthropicRestClient = anthropicRestClient;
        this.model = model;
        this.apiKey = apiKey;
    }

    @Override
    @CircuitBreaker(name = "llm")
    @Retry(name = "llm")
    public LlmResponse complete(LlmRequest request) {
        Instant start = Instant.now();
        log.debug("Calling Anthropic LLM with model '{}', maxTokens={}", model, request.maxTokens());

        Map<String, Object> requestBody = buildRequestBody(request);

        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> response = anthropicRestClient.post()
                    .uri(MESSAGES_PATH)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(requestBody)
                    .retrieve()
                    .body(Map.class);

            long durationMs = Duration.between(start, Instant.now()).toMillis();

            if (response == null) {
                log.warn("Anthropic response is null");
                return LlmResponse.empty(getProviderName());
            }

            String content = extractContent(response);
            int tokensUsed = extractTokensUsed(response);

            log.info("Anthropic LLM call completed: tokensUsed={}, durationMs={}", tokensUsed, durationMs);
            return new LlmResponse(content, getProviderName(), tokensUsed, durationMs);
        } catch (Exception e) {
            long durationMs = Duration.between(start, Instant.now()).toMillis();
            log.error("Anthropic LLM call failed after {}ms: {}", durationMs, e.getMessage());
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
            log.warn("Anthropic API key not configured");
            return false;
        }
        return true;
    }

    @Override
    public String getProviderName() {
        return "anthropic";
    }

    private Map<String, Object> buildRequestBody(LlmRequest request) {
        List<Map<String, String>> messages = List.of(
                Map.of("role", "user", "content", request.prompt())
        );

        Map<String, Object> body = new HashMap<>();
        body.put("model", model);
        body.put("messages", messages);
        body.put("max_tokens", request.maxTokens());
        body.put("temperature", request.temperature());

        if (request.systemPrompt() != null && !request.systemPrompt().isBlank()) {
            body.put("system", request.systemPrompt());
        }

        return body;
    }

    @SuppressWarnings("unchecked")
    private String extractContent(Map<String, Object> response) {
        try {
            List<Map<String, Object>> contentBlocks = (List<Map<String, Object>>) response.get("content");
            if (contentBlocks == null || contentBlocks.isEmpty()) {
                log.warn("Anthropic response has no content blocks");
                return "";
            }
            StringBuilder sb = new StringBuilder();
            for (Map<String, Object> block : contentBlocks) {
                if ("text".equals(block.get("type"))) {
                    sb.append(block.getOrDefault("text", ""));
                }
            }
            return sb.toString();
        } catch (Exception e) {
            log.warn("Failed to extract content from Anthropic response: {}", e.getMessage());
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
            int inputTokens = usage.containsKey("input_tokens")
                    ? ((Number) usage.get("input_tokens")).intValue()
                    : 0;
            int outputTokens = usage.containsKey("output_tokens")
                    ? ((Number) usage.get("output_tokens")).intValue()
                    : 0;
            return inputTokens + outputTokens;
        } catch (Exception e) {
            log.debug("Failed to extract tokens used from Anthropic response: {}", e.getMessage());
            return 0;
        }
    }
}
