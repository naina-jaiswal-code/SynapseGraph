package com.synapsegraph.profile.dto;

import java.time.Instant;
import java.util.UUID;

public record BandwidthResponse(
        UUID id,
        double currentPct,
        boolean autoCalculated,
        boolean manuallyOverridden,
        Instant lastCalculatedAt
) {
}
