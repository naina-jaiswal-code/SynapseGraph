package com.synapsegraph.notification.service;

import com.synapsegraph.common.dto.PageResponse;
import com.synapsegraph.common.exception.BusinessException;
import com.synapsegraph.common.exception.EntityNotFoundException;
import com.synapsegraph.common.exception.ErrorCode;
import com.synapsegraph.identity.repository.UserRepository;
import com.synapsegraph.integration.service.SlackIntegrationService;
import com.synapsegraph.notification.domain.Notification;
import com.synapsegraph.notification.domain.NotificationPreference;
import com.synapsegraph.notification.domain.NotificationType;
import com.synapsegraph.notification.dto.NotificationPreferenceRequest;
import com.synapsegraph.notification.dto.NotificationPreferenceResponse;
import com.synapsegraph.notification.dto.NotificationResponse;
import com.synapsegraph.notification.repository.NotificationPreferenceRepository;
import com.synapsegraph.notification.repository.NotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository notificationRepository;
    private final NotificationPreferenceRepository preferenceRepository;
    private final EmailNotificationService emailNotificationService;
    private final SlackIntegrationService slackIntegrationService;
    private final UserRepository userRepository;

    public NotificationService(NotificationRepository notificationRepository,
                               NotificationPreferenceRepository preferenceRepository,
                               @Lazy EmailNotificationService emailNotificationService,
                               @Lazy SlackIntegrationService slackIntegrationService,
                               UserRepository userRepository) {
        this.notificationRepository = notificationRepository;
        this.preferenceRepository = preferenceRepository;
        this.emailNotificationService = emailNotificationService;
        this.slackIntegrationService = slackIntegrationService;
        this.userRepository = userRepository;
    }

    public void createNotification(UUID userId, NotificationType type, String title, String message,
                                   String metadataJson) {
        try {
            NotificationPreference pref = preferenceRepository.findByUserIdAndType(userId, type)
                    .orElse(null);

            boolean inAppEnabled = pref == null || pref.isInAppEnabled();
            boolean emailEnabled = pref == null || pref.isEmailEnabled();

            if (inAppEnabled) {
                Notification notification = Notification.builder()
                        .userId(userId)
                        .type(type)
                        .title(title)
                        .message(message)
                        .read(false)
                        .metadata(metadataJson)
                        .archived(false)
                        .build();
                notificationRepository.save(notification);
                log.info("Notification created for user {}: type={}, title={}", userId, type, title);
            }

            if (emailEnabled) {
                try {
                    emailNotificationService.sendNotificationEmail(userId, type, title, message);
                } catch (Exception e) {
                    log.warn("Failed to send email notification to user {}: {}", userId, e.getMessage());
                }
            }

            try {
                slackIntegrationService.sendNotification(userId, title, message);
            } catch (Exception e) {
                log.warn("Failed to send Slack notification to user {}: {}", userId, e.getMessage());
            }
        } catch (Exception e) {
            log.error("Failed to create notification for user {}: {}", userId, e.getMessage(), e);
        }
    }

    public PageResponse<NotificationResponse> getNotifications(UUID userId, Pageable pageable) {
        Page<Notification> page = notificationRepository.findByUserIdAndArchivedFalse(userId, pageable);
        return PageResponse.from(page.map(this::toResponse));
    }

    public long getUnreadCount(UUID userId) {
        return notificationRepository.countByUserIdAndReadFalse(userId);
    }

    public void markAsRead(UUID notificationId, UUID userId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new EntityNotFoundException("Notification", notificationId));
        if (!notification.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED, "Notification does not belong to the user");
        }
        notification.setRead(true);
        notification.setReadAt(Instant.now());
        notificationRepository.save(notification);
    }

    public void markAllAsRead(UUID userId) {
        List<Notification> unread = notificationRepository.findByUserIdAndReadFalse(userId);
        Instant now = Instant.now();
        for (Notification notification : unread) {
            notification.setRead(true);
            notification.setReadAt(now);
        }
        notificationRepository.saveAll(unread);
        log.info("Marked {} notifications as read for user {}", unread.size(), userId);
    }

    public void archiveNotification(UUID notificationId, UUID userId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new EntityNotFoundException("Notification", notificationId));
        if (!notification.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED, "Notification does not belong to the user");
        }
        notification.setArchived(true);
        notificationRepository.save(notification);
    }

    public List<NotificationPreferenceResponse> getPreferences(UUID userId) {
        List<NotificationPreference> preferences = preferenceRepository.findByUserId(userId);
        if (preferences.isEmpty()) {
            preferences = createDefaultPreferences(userId);
        }
        return preferences.stream()
                .map(this::toPreferenceResponse)
                .toList();
    }

    public void updatePreference(UUID userId, NotificationPreferenceRequest request) {
        NotificationType type = parseNotificationType(request.type());
        NotificationPreference pref = preferenceRepository.findByUserIdAndType(userId, type)
                .orElseGet(() -> NotificationPreference.builder()
                        .userId(userId)
                        .type(type)
                        .build());
        pref.setInAppEnabled(request.inAppEnabled());
        pref.setEmailEnabled(request.emailEnabled());
        pref.setDndStart(parseTime(request.dndStart()));
        pref.setDndEnd(parseTime(request.dndEnd()));
        preferenceRepository.save(pref);
        log.info("Updated notification preference for user {}: type={}, inApp={}, email={}",
                userId, type, request.inAppEnabled(), request.emailEnabled());
    }

    private List<NotificationPreference> createDefaultPreferences(UUID userId) {
        List<NotificationPreference> defaults = new ArrayList<>();
        for (NotificationType type : NotificationType.values()) {
            NotificationPreference pref = NotificationPreference.builder()
                    .userId(userId)
                    .type(type)
                    .inAppEnabled(true)
                    .emailEnabled(true)
                    .build();
            defaults.add(pref);
        }
        return preferenceRepository.saveAll(defaults);
    }

    private NotificationResponse toResponse(Notification notification) {
        return new NotificationResponse(
                notification.getId(),
                notification.getType().name(),
                notification.getTitle(),
                notification.getMessage(),
                notification.isRead(),
                notification.getReadAt(),
                notification.getCreatedAt()
        );
    }

    private NotificationPreferenceResponse toPreferenceResponse(NotificationPreference pref) {
        return new NotificationPreferenceResponse(
                pref.getId(),
                pref.getType().name(),
                pref.isInAppEnabled(),
                pref.isEmailEnabled(),
                pref.getDndStart() != null ? pref.getDndStart().toString() : null,
                pref.getDndEnd() != null ? pref.getDndEnd().toString() : null
        );
    }

    private NotificationType parseNotificationType(String type) {
        try {
            return NotificationType.valueOf(type);
        } catch (IllegalArgumentException e) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Invalid notification type: " + type);
        }
    }

    private LocalTime parseTime(String time) {
        if (time == null || time.isBlank()) {
            return null;
        }
        try {
            return LocalTime.parse(time);
        } catch (DateTimeParseException e) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Invalid time format: " + time);
        }
    }
}
