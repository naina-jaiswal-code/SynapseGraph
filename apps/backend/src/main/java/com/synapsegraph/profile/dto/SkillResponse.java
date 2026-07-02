package com.synapsegraph.profile.dto;

import java.util.UUID;

public record SkillResponse(
        UUID id,
        String name,
        String category,
        String description,
        boolean isCustom
) {
}
