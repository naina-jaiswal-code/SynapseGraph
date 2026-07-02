package com.synapsegraph.ai.client;

public record LlmResponse(
        String content,
        String provider,
        int tokensUsed,
        long durationMs
) {

    public static LlmResponse empty(String provider) {
        return new LlmResponse("", provider, 0, 0);
    }

    public boolean isEmpty() {
        return content == null || content.isBlank();
    }
}
