package com.synapsegraph.ai.pipeline;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.synapsegraph.ai.dto.DeveloperProfileDto;
import com.synapsegraph.ai.dto.RecommendationRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class CandidateFetcher {

    private static final Logger log = LoggerFactory.getLogger(CandidateFetcher.class);
    private static final String PROFILES_PATH = "/profiles";
    private static final String DATA_FIELD = "data";
    private static final String SKILLS_PARAM = "skills";
    private static final String AVAILABLE_PARAM = "available";

    private final RestClient backendRestClient;
    private final ObjectMapper objectMapper;

    public CandidateFetcher(
            @Qualifier("backendRestClient") RestClient backendRestClient,
            ObjectMapper objectMapper
    ) {
        this.backendRestClient = backendRestClient;
        this.objectMapper = objectMapper;
    }

    public List<DeveloperProfileDto> fetchCandidates(RecommendationRequest request) {
        List<String> skillNames = extractSkillNames(request);

        if (skillNames.isEmpty()) {
            log.warn("No required skills in request for job '{}', fetching all profiles", request.jobId());
        }

        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> response = backendRestClient.get()
                    .uri(uriBuilder -> {
                        uriBuilder.path(PROFILES_PATH);
                        if (!skillNames.isEmpty()) {
                            uriBuilder.queryParam(SKILLS_PARAM, String.join(",", skillNames));
                        }
                        uriBuilder.queryParam(AVAILABLE_PARAM, true);
                        return uriBuilder.build();
                    })
                    .retrieve()
                    .body(Map.class);

            if (response == null || !response.containsKey(DATA_FIELD)) {
                log.warn("Backend response missing '{}' field for job '{}'", DATA_FIELD, request.jobId());
                return Collections.emptyList();
            }

            Object data = response.get(DATA_FIELD);
            List<DeveloperProfileDto> profiles = objectMapper.convertValue(
                    data, new TypeReference<>() {});

            log.info("Fetched {} candidate profiles for job '{}'", profiles.size(), request.jobId());
            return profiles;
        } catch (Exception e) {
            log.error("Failed to fetch candidate profiles from backend for job '{}': {}",
                    request.jobId(), e.getMessage());
            return Collections.emptyList();
        }
    }

    private List<String> extractSkillNames(RecommendationRequest request) {
        if (request.taskDetails() == null
                || request.taskDetails().requiredSkills() == null
                || request.taskDetails().requiredSkills().isEmpty()) {
            return Collections.emptyList();
        }

        return request.taskDetails().requiredSkills().stream()
                .map(RecommendationRequest.RequiredSkill::skill)
                .filter(skill -> skill != null && !skill.isBlank())
                .collect(Collectors.toList());
    }
}
