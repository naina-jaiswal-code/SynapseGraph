package com.synapsegraph.integration.dto;

import jakarta.validation.constraints.NotBlank;

public record GithubConnectRequest(
        @NotBlank(message = "OAuth code is required")
        String code
) {
}
