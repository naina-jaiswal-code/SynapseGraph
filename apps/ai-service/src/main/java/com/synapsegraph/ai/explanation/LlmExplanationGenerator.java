package com.synapsegraph.ai.explanation;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.synapsegraph.ai.client.LlmClient;
import com.synapsegraph.ai.client.LlmClientFactory;
import com.synapsegraph.ai.client.LlmRequest;
import com.synapsegraph.ai.client.LlmResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Primary
public class LlmExplanationGenerator implements ExplanationGenerator {

    private static final Logger log = LoggerFactory.getLogger(LlmExplanationGenerator.class);

    private static final String DEFAULT_SYSTEM_PROMPT = "You are an expert engineering talent advisor.";
    private static final String DIMENSION_SCORE_LABEL = "%s/100";
    private static final String FALLBACK_WARNING = "Falling back to template explanation generator";

    private final LlmClientFactory llmClientFactory;
    private final TemplateExplanationGenerator fallbackGenerator;
    private final ObjectMapper objectMapper;
    private final String systemPrompt;

    public LlmExplanationGenerator(
            LlmClientFactory llmClientFactory,
            TemplateExplanationGenerator fallbackGenerator,
            ObjectMapper objectMapper,
            @Value("classpath:prompts/explanation-system.txt") Resource systemPromptResource
    ) {
        this.llmClientFactory = llmClientFactory;
        this.fallbackGenerator = fallbackGenerator;
        this.objectMapper = objectMapper;
        this.systemPrompt = loadSystemPrompt(systemPromptResource);
    }

    @Override
    public ExplanationResult generate(ExplanationContext context) {
        LlmClient client = llmClientFactory.getClient();

        if (!client.isAvailable()) {
            log.warn("LLM client '{}' is not available. {}", client.getProviderName(), FALLBACK_WARNING);
            return fallbackGenerator.generate(context);
        }

        String userPrompt = buildUserPrompt(context);
        LlmRequest request = new LlmRequest(userPrompt, systemPrompt, LlmRequest.DEFAULT_MAX_TOKENS, 0.3);

        try {
            LlmResponse response = client.complete(request);
            if (response.isEmpty()) {
                log.warn("LLM returned empty response. {}", FALLBACK_WARNING);
                return fallbackGenerator.generate(context);
            }

            return parseLlmResponse(response.content());
        } catch (Exception e) {
            log.warn("LLM explanation generation failed: {}. {}", e.getMessage(), FALLBACK_WARNING);
            return fallbackGenerator.generate(context);
        }
    }

    private String buildUserPrompt(ExplanationContext context) {
        StringBuilder sb = new StringBuilder();
        sb.append("Task:\n");
        sb.append("  Title: ").append(nullSafe(context.taskTitle())).append("\n");
        sb.append("  Description: ").append(nullSafe(context.taskDescription())).append("\n");
        sb.append("  Required Skills: ").append(context.dimensionScores() != null ? "see scores" : "N/A").append("\n");
        sb.append("  Complexity: N/A\n");
        sb.append("  Timeline: N/A\n\n");

        sb.append("Developer: ").append(nullSafe(context.developerName())).append("\n");
        sb.append("  Title: ").append(nullSafe(context.developerTitle())).append("\n");
        sb.append("  Skills: ").append(formatList(context.recentProjects())).append("\n");
        sb.append("  Interests: N/A\n");
        sb.append("  Recent Projects: ").append(formatList(context.recentProjects())).append("\n");
        sb.append("  Career Goals: ").append(formatList(context.careerGoals())).append("\n");
        sb.append("  Current Bandwidth: ").append(String.format("%.0f%%", context.bandwidthPct())).append("\n");
        sb.append("  Past Assignment Rating: N/A\n\n");

        sb.append("Scores:\n");
        if (context.dimensionScores() != null) {
            context.dimensionScores().forEach((dim, score) ->
                    sb.append("  ").append(humanizeDimension(dim)).append(": ")
                            .append(DIMENSION_SCORE_LABEL.formatted(String.format("%.0f", score)))
                            .append("\n"));
        }
        sb.append("\nGenerate the explanation following the system instructions.");

        return sb.toString();
    }

    private ExplanationResult parseLlmResponse(String content) {
        String json = extractJson(content);
        if (json == null) {
            log.warn("Could not extract JSON from LLM response, using raw content");
            return new ExplanationResult(content.trim(), null);
        }

        try {
            return objectMapper.readValue(json, ExplanationResult.class);
        } catch (Exception e) {
            log.warn("Failed to parse LLM JSON response: {}. Using raw content", e.getMessage());
            return new ExplanationResult(content.trim(), null);
        }
    }

    private String extractJson(String content) {
        int start = content.indexOf('{');
        int end = content.lastIndexOf('}');
        if (start >= 0 && end > start) {
            return content.substring(start, end + 1);
        }
        return null;
    }

    private String loadSystemPrompt(Resource resource) {
        try (InputStream is = resource.getInputStream()) {
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        } catch (Exception e) {
            log.warn("Failed to load system prompt from classpath: {}", e.getMessage());
            return DEFAULT_SYSTEM_PROMPT;
        }
    }

    private String nullSafe(String value) {
        return value != null ? value : "N/A";
    }

    private String formatList(List<String> items) {
        if (items == null || items.isEmpty()) {
            return "N/A";
        }
        return items.stream().limit(5).collect(Collectors.joining(", "));
    }

    private String humanizeDimension(String dimensionName) {
        if (dimensionName == null || dimensionName.isBlank()) {
            return dimensionName;
        }
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < dimensionName.length(); i++) {
            char c = dimensionName.charAt(i);
            if (i == 0) {
                result.append(Character.toUpperCase(c));
            } else if (Character.isUpperCase(c)) {
                result.append(' ').append(Character.toLowerCase(c));
            } else {
                result.append(c);
            }
        }
        return result.toString();
    }
}
