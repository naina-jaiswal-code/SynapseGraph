package com.synapsegraph.ai.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.CompletableFuture;

@Component
@ConditionalOnProperty(name = "ai.provider", havingValue = "mock", matchIfMissing = false)
public class MockLlmClient implements LlmClient {

    private static final Logger log = LoggerFactory.getLogger(MockLlmClient.class);
    private static final String MOCK_EXPLANATION_TEMPLATE =
            """
            %s is a strong match for this task. Key strengths include relevant skills \
            and experience that align well with the requirements. \
            [Note: This is a mock LLM response for development and testing.]""";

    @Override
    public LlmResponse complete(LlmRequest request) {
        Instant start = Instant.now();
        log.debug("Mock LLM completing request with prompt length {}", request.prompt().length());

        String content = MOCK_EXPLANATION_TEMPLATE.formatted("The developer");

        long durationMs = Duration.between(start, Instant.now()).toMillis();
        return new LlmResponse(content, getProviderName(), 0, durationMs);
    }

    @Override
    public CompletableFuture<LlmResponse> completeAsync(LlmRequest request) {
        return CompletableFuture.completedFuture(complete(request));
    }

    @Override
    public boolean isAvailable() {
        return true;
    }

    @Override
    public String getProviderName() {
        return "mock";
    }
}
