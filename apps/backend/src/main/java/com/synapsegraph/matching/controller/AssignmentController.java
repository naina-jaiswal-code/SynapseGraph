package com.synapsegraph.matching.controller;

import com.synapsegraph.common.dto.ApiResponse;
import com.synapsegraph.identity.security.UserPrincipal;
import com.synapsegraph.matching.dto.AssignmentActionRequest;
import com.synapsegraph.matching.dto.AssignmentRequest;
import com.synapsegraph.matching.dto.AssignmentResponse;
import com.synapsegraph.matching.service.AssignmentService;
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
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@Tag(name = "Assignments")
public class AssignmentController {

    private final AssignmentService assignmentService;

    public AssignmentController(AssignmentService assignmentService) {
        this.assignmentService = assignmentService;
    }

    @PostMapping("/api/v1/tasks/{taskId}/assignments")
    @PreAuthorize("hasAnyRole('MANAGER','ADMIN')")
    public ResponseEntity<ApiResponse<AssignmentResponse>> createAssignment(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID taskId,
            @Valid @RequestBody AssignmentRequest request) {
        AssignmentResponse response = assignmentService.createAssignment(taskId, principal.getId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(response));
    }

    @GetMapping("/api/v1/tasks/{taskId}/assignments")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<List<AssignmentResponse>> getTaskAssignments(@PathVariable UUID taskId) {
        return ApiResponse.success(assignmentService.getAssignmentsByTask(taskId));
    }

    @PostMapping("/api/v1/tasks/{taskId}/assignments/{assignmentId}/accept")
    @PreAuthorize("hasRole('DEVELOPER')")
    public ApiResponse<AssignmentResponse> acceptAssignment(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID taskId,
            @PathVariable UUID assignmentId,
            @Valid @RequestBody(required = false) AssignmentActionRequest request) {
        String comment = request != null ? request.reason() : null;
        return ApiResponse.success(
                assignmentService.acceptAssignment(assignmentId, principal.getId(), comment));
    }

    @PostMapping("/api/v1/tasks/{taskId}/assignments/{assignmentId}/decline")
    @PreAuthorize("hasRole('DEVELOPER')")
    public ApiResponse<AssignmentResponse> declineAssignment(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID taskId,
            @PathVariable UUID assignmentId,
            @Valid @RequestBody(required = false) AssignmentActionRequest request) {
        String reason = request != null ? request.reason() : null;
        return ApiResponse.success(
                assignmentService.declineAssignment(assignmentId, principal.getId(), reason));
    }

    @PostMapping("/api/v1/tasks/{taskId}/assignments/{assignmentId}/complete")
    @PreAuthorize("hasAnyRole('MANAGER','ADMIN')")
    public ApiResponse<AssignmentResponse> completeAssignment(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID taskId,
            @PathVariable UUID assignmentId,
            @Valid @RequestBody(required = false) AssignmentActionRequest request) {
        String outcomeSummary = request != null ? request.outcomeSummary() : null;
        Integer performanceRating = request != null ? request.performanceRating() : null;
        return ApiResponse.success(assignmentService.completeAssignment(
                assignmentId, principal.getId(), outcomeSummary, performanceRating));
    }

    @PostMapping("/api/v1/tasks/{taskId}/assignments/{assignmentId}/cancel")
    @PreAuthorize("hasAnyRole('MANAGER','ADMIN')")
    public ApiResponse<AssignmentResponse> cancelAssignment(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID taskId,
            @PathVariable UUID assignmentId,
            @Valid @RequestBody(required = false) AssignmentActionRequest request) {
        String reason = request != null ? request.reason() : null;
        return ApiResponse.success(
                assignmentService.cancelAssignment(assignmentId, principal.getId(), reason));
    }

    @GetMapping("/api/v1/assignments")
    @PreAuthorize("hasAnyRole('DEVELOPER','MANAGER','ADMIN')")
    public ApiResponse<List<AssignmentResponse>> listMyAssignments(
            @AuthenticationPrincipal UserPrincipal principal) {
        boolean isDeveloper = principal.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_DEVELOPER"));
        List<AssignmentResponse> assignments = isDeveloper
                ? assignmentService.getAssignmentsByDeveloper(principal.getId())
                : assignmentService.getAssignmentsByManager(principal.getId());
        return ApiResponse.success(assignments);
    }
}
