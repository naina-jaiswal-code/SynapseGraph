package com.synapsegraph.ai.controller;

import com.synapsegraph.ai.client.LlmClientFactory;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/ai")
@Tag(name = "Health", description = "AI service health and status")
public class HealthController {

    private final LlmClientFactory llmClientFactory;

    public HealthController(LlmClientFactory llmClientFactory) {
        this.llmClientFactory = llmClientFactory;
    }

    @GetMapping("/health")
    @Operation(summary = "Get AI service health status", description = "Returns service status including LLM provider availability")
    public ResponseEntity<Map<String, Object>> health() {
        String provider = llmClientFactory.getConfiguredProviderName();
        boolean available = llmClientFactory.getClient().isAvailable();

        return ResponseEntity.ok(Map.of(
                "status", "UP",
                "llmProvider", provider,
                "llmAvailable", available,
                "timestamp", Instant.now().toString()
        ));
    }
}
