package com.synapsegraph.integration.dto;

import jakarta.validation.constraints.NotBlank;

public record SlackConnectRequest(
        @NotBlank(message = "Webhook URL is required")
        String webhookUrl
) {
}
