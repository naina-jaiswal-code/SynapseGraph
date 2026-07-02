package com.synapsegraph.ai.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class LlmClientFactory {

    private static final Logger log = LoggerFactory.getLogger(LlmClientFactory.class);
    private static final String FALLBACK_PROVIDER = "mock";

    private final List<LlmClient> clients;
    private final String configuredProvider;

    public LlmClientFactory(
            List<LlmClient> clients,
            @Value("${ai.provider:mock}") String configuredProvider
    ) {
        this.clients = clients;
        this.configuredProvider = configuredProvider;
    }

    public LlmClient getClient() {
        return clients.stream()
                .filter(client -> client.getProviderName().equals(configuredProvider))
                .filter(LlmClient::isAvailable)
                .findFirst()
                .orElseGet(this::fallbackToMock);
    }

    public String getConfiguredProviderName() {
        return configuredProvider;
    }

    private LlmClient fallbackToMock() {
        log.warn("No available LLM client for provider '{}', falling back to {}", configuredProvider, FALLBACK_PROVIDER);

        return clients.stream()
                .filter(client -> client.getProviderName().equals(FALLBACK_PROVIDER))
                .findFirst()
                .orElseGet(() -> {
                    log.warn("Mock LLM client not found in context, creating inline instance");
                    return new MockLlmClient();
                });
    }
}
