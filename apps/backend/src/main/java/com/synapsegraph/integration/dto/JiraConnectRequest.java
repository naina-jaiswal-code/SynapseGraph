package com.synapsegraph.integration.dto;

import jakarta.validation.constraints.NotBlank;

public record JiraConnectRequest(
        @NotBlank(message = "Server URL is required")
        String serverUrl,

        @NotBlank(message = "Email is required")
        String email,

        @NotBlank(message = "API token is required")
        String apiToken,

        @NotBlank(message = "Project key is required")
        String projectKey
) {
}
