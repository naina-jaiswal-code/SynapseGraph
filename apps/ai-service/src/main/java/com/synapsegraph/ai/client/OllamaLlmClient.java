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
import java.util.Map;

@Component
@ConditionalOnProperty(name = "ai.provider", havingValue = "ollama")
public class OllamaLlmClient implements LlmClient {

    private static final Logger log = LoggerFactory.getLogger(OllamaLlmClient.class);
    private static final String GENERATE_PATH = "/api/generate";
    private static final String RESPONSE_FIELD = "response";
    private static final String EVAL_COUNT_FIELD = "eval_count";
    private static final String MODEL_FIELD = "model";
    private static final String PROMPT_FIELD = "prompt";
    private static final String STREAM_FIELD = "stream";
    private static final String OPTIONS_FIELD = "options";
    private static final String TEMPERATURE_FIELD = "temperature";
    private static final String NUM_PREDICT_FIELD = "num_predict";

    private final RestClient ollamaRestClient;
    private final String model;

    public OllamaLlmClient(
            @Qualifier("ollamaRestClient") RestClient ollamaRestClient,
            @Value("${ai.ollama.model:qwen2.5:14b}") String model
    ) {
        this.ollamaRestClient = ollamaRestClient;
        this.model = model;
    }

    @Override
    @CircuitBreaker(name = "llm")
    @Retry(name = "llm")
    public LlmResponse complete(LlmRequest request) {
        Instant start = Instant.now();
        log.debug("Calling Ollama LLM with model '{}', maxTokens={}", model, request.maxTokens());

        Map<String, Object> requestBody = buildRequestBody(request);

        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> response = ollamaRestClient.post()
                    .uri(GENERATE_PATH)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(requestBody)
                    .retrieve()
                    .body(Map.class);

            long durationMs = Duration.between(start, Instant.now()).toMillis();

            if (response == null || !response.containsKey(RESPONSE_FIELD)) {
                log.warn("Ollama response missing '{}' field", RESPONSE_FIELD);
                return LlmResponse.empty(getProviderName());
            }

            String content = String.valueOf(response.get(RESPONSE_FIELD));
            int tokensUsed = response.containsKey(EVAL_COUNT_FIELD)
                    ? ((Number) response.get(EVAL_COUNT_FIELD)).intValue()
                    : 0;

            log.info("Ollama LLM call completed: tokensUsed={}, durationMs={}", tokensUsed, durationMs);
            return new LlmResponse(content, getProviderName(), tokensUsed, durationMs);
        } catch (Exception e) {
            long durationMs = Duration.between(start, Instant.now()).toMillis();
            log.error("Ollama LLM call failed after {}ms: {}", durationMs, e.getMessage());
            throw e;
        }
    }

    @Override
    public java.util.concurrent.CompletableFuture<LlmResponse> completeAsync(LlmRequest request) {
        return java.util.concurrent.CompletableFuture.supplyAsync(() -> complete(request));
    }

    @Override
    public boolean isAvailable() {
        try {
            ollamaRestClient.get()
                    .uri("/api/tags")
                    .retrieve()
                    .toBodilessEntity();
            log.debug("Ollama is available");
            return true;
        } catch (Exception e) {
            log.warn("Ollama is not available: {}", e.getMessage());
            return false;
        }
    }

    @Override
    public String getProviderName() {
        return "ollama";
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> buildRequestBody(LlmRequest request) {
        String fullPrompt = request.systemPrompt() != null && !request.systemPrompt().isBlank()
                ? request.systemPrompt() + "\n\n" + request.prompt()
                : request.prompt();

        return Map.of(
                MODEL_FIELD, model,
                PROMPT_FIELD, fullPrompt,
                STREAM_FIELD, false,
                OPTIONS_FIELD, Map.of(
                        TEMPERATURE_FIELD, request.temperature(),
                        NUM_PREDICT_FIELD, request.maxTokens()
                )
        );
    }
}
