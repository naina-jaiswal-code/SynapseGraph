package com.synapsegraph.matching.dto;

import java.util.UUID;

public record TaskRequirementResponse(
        UUID id,
        UUID skillId,
        String skillName,
        String minProficiency,
        double weight
) {
}
