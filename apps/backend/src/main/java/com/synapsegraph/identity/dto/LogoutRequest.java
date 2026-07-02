package com.synapsegraph.identity.dto;

public record LogoutRequest(
        String refreshToken
) {
}
