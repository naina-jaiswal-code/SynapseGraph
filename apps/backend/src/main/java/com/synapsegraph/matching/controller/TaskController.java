package com.synapsegraph.matching.controller;

import com.synapsegraph.common.dto.ApiResponse;
import com.synapsegraph.common.dto.PageResponse;
import com.synapsegraph.identity.security.UserPrincipal;
import com.synapsegraph.matching.dto.TaskRequest;
import com.synapsegraph.matching.dto.TaskResponse;
import com.synapsegraph.matching.service.TaskService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/tasks")
@Tag(name = "Tasks")
public class TaskController {

    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('MANAGER','ADMIN')")
    public ResponseEntity<ApiResponse<TaskResponse>> createTask(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody TaskRequest request) {
        TaskResponse response = taskService.createTask(principal.getId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(response));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('MANAGER','ADMIN','DEVELOPER')")
    public ApiResponse<PageResponse<TaskResponse>> listTasks(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) String role,
            Pageable pageable) {
        boolean asDeveloper;
        if (role != null && !role.isBlank()) {
            asDeveloper = "developer".equalsIgnoreCase(role);
        } else {
            asDeveloper = principal.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_DEVELOPER"));
        }
        PageResponse<TaskResponse> tasks = asDeveloper
                ? taskService.getTasksByDeveloper(principal.getId(), pageable)
                : taskService.getTasksByManager(principal.getId(), pageable);
        return ApiResponse.success(tasks);
    }

    @GetMapping("/{taskId}")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<TaskResponse> getTask(@PathVariable UUID taskId) {
        return ApiResponse.success(taskService.getTask(taskId));
    }

    @PutMapping("/{taskId}")
    @PreAuthorize("hasAnyRole('MANAGER','ADMIN')")
    public ApiResponse<TaskResponse> updateTask(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID taskId,
            @Valid @RequestBody TaskRequest request) {
        return ApiResponse.success(taskService.updateTask(taskId, principal.getId(), request));
    }

    @DeleteMapping("/{taskId}")
    @PreAuthorize("hasAnyRole('MANAGER','ADMIN')")
    public ApiResponse<Void> cancelTask(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID taskId,
            @Valid @RequestBody TaskCancelRequest request) {
        taskService.cancelTask(taskId, principal.getId(), request.reason());
        return ApiResponse.success(null);
    }

    public record TaskCancelRequest(String reason) {
    }
}
