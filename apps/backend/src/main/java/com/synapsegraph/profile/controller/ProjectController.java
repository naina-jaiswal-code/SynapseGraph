package com.synapsegraph.profile.controller;

import com.synapsegraph.common.dto.ApiResponse;
import com.synapsegraph.identity.security.UserPrincipal;
import com.synapsegraph.profile.dto.ProjectRequest;
import com.synapsegraph.profile.dto.ProjectResponse;
import com.synapsegraph.profile.service.ProjectService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/profiles/me/projects")
@Tag(name = "Projects")
public class ProjectController {

    private final ProjectService projectService;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('DEVELOPER','MANAGER','ADMIN')")
    public ApiResponse<List<ProjectResponse>> listProjects(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(projectService.listProjects(principal.getId()));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('DEVELOPER','MANAGER','ADMIN')")
    public ResponseEntity<ApiResponse<ProjectResponse>> addProject(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody ProjectRequest request) {
        ProjectResponse response = projectService.addProject(principal.getId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(response));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('DEVELOPER','MANAGER','ADMIN')")
    public ApiResponse<ProjectResponse> updateProject(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID id,
            @Valid @RequestBody ProjectRequest request) {
        return ApiResponse.success(projectService.updateProject(principal.getId(), id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('DEVELOPER','MANAGER','ADMIN')")
    public ApiResponse<Void> removeProject(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID id) {
        projectService.removeProject(principal.getId(), id);
        return ApiResponse.success(null);
    }
}
