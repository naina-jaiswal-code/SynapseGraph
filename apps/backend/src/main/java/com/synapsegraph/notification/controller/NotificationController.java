package com.synapsegraph.notification.controller;

import com.synapsegraph.common.dto.ApiResponse;
import com.synapsegraph.common.dto.PageResponse;
import com.synapsegraph.identity.security.UserPrincipal;
import com.synapsegraph.notification.dto.NotificationPreferenceRequest;
import com.synapsegraph.notification.dto.NotificationPreferenceResponse;
import com.synapsegraph.notification.dto.NotificationResponse;
import com.synapsegraph.notification.service.NotificationService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/notifications")
@Tag(name = "Notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public ApiResponse<PageResponse<NotificationResponse>> getNotifications(
            @AuthenticationPrincipal UserPrincipal principal,
            Pageable pageable) {
        return ApiResponse.success(notificationService.getNotifications(principal.getId(), pageable));
    }

    @GetMapping("/unread-count")
    public ApiResponse<Map<String, Long>> getUnreadCount(@AuthenticationPrincipal UserPrincipal principal) {
        long count = notificationService.getUnreadCount(principal.getId());
        return ApiResponse.success(Map.of("unreadCount", count));
    }

    @PutMapping("/{id}/read")
    public ApiResponse<Void> markAsRead(@PathVariable UUID id,
                                        @AuthenticationPrincipal UserPrincipal principal) {
        notificationService.markAsRead(id, principal.getId());
        return ApiResponse.success(null);
    }

    @PutMapping("/read-all")
    public ApiResponse<Void> markAllAsRead(@AuthenticationPrincipal UserPrincipal principal) {
        notificationService.markAllAsRead(principal.getId());
        return ApiResponse.success(null);
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> archiveNotification(@PathVariable UUID id,
                                                  @AuthenticationPrincipal UserPrincipal principal) {
        notificationService.archiveNotification(id, principal.getId());
        return ApiResponse.success(null);
    }

    @GetMapping("/preferences")
    public ApiResponse<List<NotificationPreferenceResponse>> getPreferences(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(notificationService.getPreferences(principal.getId()));
    }

    @PutMapping("/preferences")
    public ApiResponse<Void> updatePreference(@AuthenticationPrincipal UserPrincipal principal,
                                              @Valid @RequestBody NotificationPreferenceRequest request) {
        notificationService.updatePreference(principal.getId(), request);
        return ApiResponse.success(null);
    }
}
