package com.synapsegraph.ai.client;

import java.util.concurrent.CompletableFuture;

public interface LlmClient {

    LlmResponse complete(LlmRequest request);

    CompletableFuture<LlmResponse> completeAsync(LlmRequest request);

    boolean isAvailable();

    String getProviderName();
}
