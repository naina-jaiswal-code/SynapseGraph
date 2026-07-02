package com.synapsegraph.integration.dto;

import java.time.Instant;
import java.util.UUID;

public record IntegrationResponse(
        UUID id,
        String provider,
        boolean connected,
        Instant lastSyncedAt
) {
}
