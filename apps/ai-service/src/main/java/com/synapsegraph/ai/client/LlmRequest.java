package com.synapsegraph.ai.client;

public record LlmRequest(
        String prompt,
        String systemPrompt,
        int maxTokens,
        double temperature
) {

    public static final int DEFAULT_MAX_TOKENS = 500;
    public static final double DEFAULT_TEMPERATURE = 0.3;

    public static LlmRequest of(String prompt) {
        return new LlmRequest(prompt, null, DEFAULT_MAX_TOKENS, DEFAULT_TEMPERATURE);
    }

    public static LlmRequest of(String prompt, String systemPrompt) {
        return new LlmRequest(prompt, systemPrompt, DEFAULT_MAX_TOKENS, DEFAULT_TEMPERATURE);
    }

    public LlmRequest withPrompt(String newPrompt) {
        return new LlmRequest(newPrompt, this.systemPrompt, this.maxTokens, this.temperature);
    }

    public LlmRequest withMaxTokens(int newMaxTokens) {
        return new LlmRequest(this.prompt, this.systemPrompt, newMaxTokens, this.temperature);
    }

    public LlmRequest withTemperature(double newTemperature) {
        return new LlmRequest(this.prompt, this.systemPrompt, this.maxTokens, newTemperature);
    }
}
