package com.synapsegraph.notification.dto;

import java.util.UUID;

public record NotificationPreferenceResponse(
        UUID id,
        String type,
        boolean inAppEnabled,
        boolean emailEnabled,
        String dndStart,
        String dndEnd
) {
}
