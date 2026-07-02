package com.synapsegraph.matching.controller;

import com.synapsegraph.common.dto.ApiResponse;
import com.synapsegraph.identity.security.UserPrincipal;
import com.synapsegraph.matching.dto.RecommendationFeedbackRequest;
import com.synapsegraph.matching.dto.RecommendationResponse;
import com.synapsegraph.matching.service.RecommendationService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/tasks/{taskId}/recommendations")
@Tag(name = "Recommendations")
public class RecommendationController {

    private final RecommendationService recommendationService;

    public RecommendationController(RecommendationService recommendationService) {
        this.recommendationService = recommendationService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('MANAGER','ADMIN')")
    public ApiResponse<List<RecommendationResponse>> getRecommendations(@PathVariable UUID taskId) {
        return ApiResponse.success(recommendationService.getRecommendations(taskId));
    }

    @PostMapping("/regenerate")
    @PreAuthorize("hasAnyRole('MANAGER','ADMIN')")
    public ResponseEntity<ApiResponse<Void>> regenerateRecommendations(@PathVariable UUID taskId) {
        recommendationService.regenerateRecommendations(taskId);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(ApiResponse.success(null));
    }

    @PostMapping("/{recommendationId}/shortlist")
    @PreAuthorize("hasAnyRole('MANAGER','ADMIN')")
    public ApiResponse<Void> shortlistRecommendation(@PathVariable UUID taskId,
                                                     @PathVariable UUID recommendationId) {
        recommendationService.shortlistRecommendation(recommendationId);
        return ApiResponse.success(null);
    }

    @PostMapping("/{recommendationId}/feedback")
    @PreAuthorize("hasAnyRole('MANAGER','ADMIN')")
    public ApiResponse<Void> submitFeedback(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID taskId,
            @PathVariable UUID recommendationId,
            @Valid @RequestBody RecommendationFeedbackRequest request) {
        recommendationService.submitFeedback(recommendationId, principal.getId(), request);
        return ApiResponse.success(null);
    }
}
