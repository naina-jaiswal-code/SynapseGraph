package com.synapsegraph.notification.dto;

import jakarta.validation.constraints.NotBlank;

public record NotificationPreferenceRequest(
        @NotBlank String type,
        boolean inAppEnabled,
        boolean emailEnabled,
        String dndStart,
        String dndEnd
) {
}
