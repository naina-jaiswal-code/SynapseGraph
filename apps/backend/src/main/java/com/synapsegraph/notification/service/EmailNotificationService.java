package com.synapsegraph.notification.service;

import com.synapsegraph.identity.domain.User;
import com.synapsegraph.identity.repository.UserRepository;
import com.synapsegraph.notification.domain.NotificationPreference;
import com.synapsegraph.notification.domain.NotificationType;
import com.synapsegraph.notification.repository.NotificationPreferenceRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Optional;
import java.util.UUID;

@Service
public class EmailNotificationService {

    private static final Logger log = LoggerFactory.getLogger(EmailNotificationService.class);

    private final UserRepository userRepository;
    private final NotificationPreferenceRepository preferenceRepository;

    public EmailNotificationService(UserRepository userRepository,
                                    NotificationPreferenceRepository preferenceRepository) {
        this.userRepository = userRepository;
        this.preferenceRepository = preferenceRepository;
    }

    public void sendNotificationEmail(UUID userId, NotificationType type, String title, String message) {
        try {
            Optional<User> userOpt = userRepository.findById(userId);
            if (userOpt.isEmpty()) {
                log.warn("Cannot send email notification: user {} not found", userId);
                return;
            }
            User user = userOpt.get();
            String email = user.getEmail();

            Optional<NotificationPreference> prefOpt = preferenceRepository.findByUserIdAndType(userId, type);
            if (prefOpt.isPresent()) {
                NotificationPreference pref = prefOpt.get();
                if (!pref.isEmailEnabled()) {
                    log.debug("Email notifications disabled for user {} type {}", userId, type);
                    return;
                }
                if (isWithinDndWindow(pref)) {
                    log.debug("Skipping email to user {} — within DND window", userId);
                    return;
                }
            }

            // TODO: Integrate with JavaMailSender for production email delivery
            log.info("Email notification sent to {}: [{}] {}", email, type, title);
        } catch (Exception e) {
            log.error("Failed to send email notification to user {}: {}", userId, e.getMessage(), e);
        }
    }

    private boolean isWithinDndWindow(NotificationPreference pref) {
        if (pref.getDndStart() == null || pref.getDndEnd() == null) {
            return false;
        }
        LocalTime now = LocalTime.now(ZoneId.systemDefault());
        LocalTime start = pref.getDndStart();
        LocalTime end = pref.getDndEnd();
        if (start.isBefore(end)) {
            return !now.isBefore(start) && now.isBefore(end);
        } else {
            return !now.isBefore(start) || now.isBefore(end);
        }
    }
}
