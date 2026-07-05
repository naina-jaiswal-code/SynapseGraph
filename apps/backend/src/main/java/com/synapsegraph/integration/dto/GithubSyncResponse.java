package com.synapsegraph.integration.dto;

import java.util.List;

public record GithubSyncResponse(
        int reposSynced,
        List<String> languagesDetected,
        List<String> suggestedSkills,
        List<String> importedSkills
) {
}
