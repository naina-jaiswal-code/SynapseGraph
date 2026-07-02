package com.synapsegraph.integration.dto;

public record JiraSyncResponse(
        int issuesImported,
        int tasksCreated
) {
}
