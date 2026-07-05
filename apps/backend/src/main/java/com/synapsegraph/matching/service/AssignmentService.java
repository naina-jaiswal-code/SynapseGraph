package com.synapsegraph.matching.service;

import com.synapsegraph.common.exception.BusinessException;
import com.synapsegraph.common.exception.EntityNotFoundException;
import com.synapsegraph.common.exception.ErrorCode;
import com.synapsegraph.identity.domain.User;
import com.synapsegraph.identity.repository.UserRepository;
import com.synapsegraph.integration.domain.Integration;
import com.synapsegraph.integration.domain.IntegrationProvider;
import com.synapsegraph.integration.repository.IntegrationRepository;
import com.synapsegraph.integration.service.GithubIntegrationService;
import com.synapsegraph.integration.service.SlackIntegrationService;
import com.synapsegraph.matching.domain.Assignment;
import com.synapsegraph.matching.domain.AssignmentStatus;
import com.synapsegraph.matching.domain.Task;
import com.synapsegraph.matching.domain.TaskStatus;
import com.synapsegraph.matching.dto.AssignmentRequest;
import com.synapsegraph.matching.dto.AssignmentResponse;
import com.synapsegraph.matching.repository.AssignmentRepository;
import com.synapsegraph.matching.repository.RecommendationRepository;
import com.synapsegraph.matching.repository.TaskRepository;
import com.synapsegraph.notification.domain.NotificationType;
import com.synapsegraph.notification.service.NotificationService;
import com.synapsegraph.profile.repository.BandwidthRepository;
import com.synapsegraph.profile.repository.ProfileRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Transactional
public class AssignmentService {

    private static final Logger log = LoggerFactory.getLogger(AssignmentService.class);

    private final AssignmentRepository assignmentRepository;
    private final TaskRepository taskRepository;
    private final UserRepository userRepository;
    private final BandwidthRepository bandwidthRepository;
    private final ProfileRepository profileRepository;
    private final RecommendationRepository recommendationRepository;
    private final TaskService taskService;
    private final NotificationService notificationService;
    private final GithubIntegrationService githubService;
    private final IntegrationRepository integrationRepository;
    private final SlackIntegrationService slackService;

    public AssignmentService(AssignmentRepository assignmentRepository,
                             TaskRepository taskRepository,
                             UserRepository userRepository,
                             BandwidthRepository bandwidthRepository,
                             ProfileRepository profileRepository,
                             RecommendationRepository recommendationRepository,
                             TaskService taskService,
                             @Lazy NotificationService notificationService,
                             @Lazy GithubIntegrationService githubService,
                             IntegrationRepository integrationRepository,
                             @Lazy SlackIntegrationService slackService) {
        this.assignmentRepository = assignmentRepository;
        this.taskRepository = taskRepository;
        this.userRepository = userRepository;
        this.bandwidthRepository = bandwidthRepository;
        this.profileRepository = profileRepository;
        this.recommendationRepository = recommendationRepository;
        this.taskService = taskService;
        this.notificationService = notificationService;
        this.githubService = githubService;
        this.integrationRepository = integrationRepository;
        this.slackService = slackService;
    }

    public AssignmentResponse createAssignment(UUID taskId, UUID managerId, AssignmentRequest request) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new EntityNotFoundException("Task", taskId));
        if (!task.getCreatedBy().equals(managerId)) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED, "Only the task owner can create assignments");
        }
        if (task.getStatus() != TaskStatus.OPEN && task.getStatus() != TaskStatus.RECOMMENDATIONS_GENERATED) {
            throw new BusinessException(ErrorCode.BUSINESS_RULE_VIOLATION, "Task is not available for assignment");
        }
        userRepository.findById(request.developerId())
                .orElseThrow(() -> new EntityNotFoundException("User", request.developerId()));

        Assignment assignment = Assignment.builder()
                .task(task)
                .developerId(request.developerId())
                .managerId(managerId)
                .status(AssignmentStatus.PENDING)
                .allocationPct(request.allocationPct() != null ? request.allocationPct() : new BigDecimal("100.00"))
                .message(request.message())
                .assignedAt(Instant.now())
                .build();
        assignment = assignmentRepository.save(assignment);
        log.info("Assignment {} created for task {} to developer {}",
                assignment.getId(), taskId, request.developerId());
        try {
            notificationService.createNotification(
                    request.developerId(),
                    NotificationType.ASSIGNMENT_REQUEST,
                    "New assignment request",
                    "You have been assigned to '" + task.getTitle() + "'",
                    null);
            slackService.sendAssignmentNotification(
                    request.developerId(),
                    "New Assignment Request",
                    "You have been assigned to *" + task.getTitle() + "*\n" +
                            (request.message() != null ? request.message() + "\n" : "") +
                            "Accept or decline below:",
                    taskId, assignment.getId(), null);
        } catch (Exception e) {
            log.warn("Failed to send assignment request notification: {}", e.getMessage());
        }
        return toSingleResponse(assignment);
    }

    public AssignmentResponse acceptAssignment(UUID assignmentId, UUID developerId, String comment) {
        Assignment assignment = findAssignment(assignmentId);
        if (!assignment.getDeveloperId().equals(developerId)) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED, "Assignment does not belong to the developer");
        }
        if (assignment.getStatus() != AssignmentStatus.PENDING) {
            throw new BusinessException(ErrorCode.BUSINESS_RULE_VIOLATION, "Assignment is not pending");
        }
        assignment.setStatus(AssignmentStatus.ACCEPTED);
        assignment.setAcceptedAt(Instant.now());
        assignmentRepository.save(assignment);

        try {
            User developer = userRepository.findById(developerId).orElse(null);
            String developerName = developer != null
                    ? (developer.getFirstName() + " " + developer.getLastName()).trim()
                    : "Developer";
            notificationService.createNotification(
                    assignment.getTask().getCreatedBy(),
                    NotificationType.ASSIGNMENT_ACCEPTED,
                    "Assignment accepted",
                    developerName + " accepted assignment for '"
                            + assignment.getTask().getTitle() + "'",
                    null);
        } catch (Exception e) {
            log.warn("Failed to send assignment accepted notification: {}", e.getMessage());
        }

        taskService.assignTask(assignment.getTask().getId(), developerId);
        recalculateBandwidth(developerId);

        try {
            Task task = assignment.getTask();
            if (task.getExternalRef() != null && "GITHUB".equals(task.getExternalSource())) {
                Integration githubIntegration = integrationRepository
                        .findByUserIdAndProvider(developerId, IntegrationProvider.GITHUB)
                        .orElse(null);
                if (githubIntegration != null && githubIntegration.isConnected()) {
                    String githubUsername = githubIntegration.getMetadata();
                    if (githubUsername != null) {
                        com.fasterxml.jackson.databind.JsonNode meta =
                                new com.fasterxml.jackson.databind.ObjectMapper().readTree(githubUsername);
                        String username = meta.path("username").asText("");
                        if (!username.isEmpty()) {
                            githubService.assignIssue(developerId, task.getExternalRef(), username);
                            log.info("GitHub issue {} auto-assigned to {}", task.getExternalRef(), username);
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.warn("Failed to auto-assign GitHub issue: {}", e.getMessage());
        }

        log.info("Assignment {} accepted by developer {}", assignmentId, developerId);
        return toSingleResponse(assignment);
    }

    public AssignmentResponse declineAssignment(UUID assignmentId, UUID developerId, String reason) {
        Assignment assignment = findAssignment(assignmentId);
        if (!assignment.getDeveloperId().equals(developerId)) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED, "Assignment does not belong to the developer");
        }
        if (assignment.getStatus() != AssignmentStatus.PENDING) {
            throw new BusinessException(ErrorCode.BUSINESS_RULE_VIOLATION, "Assignment is not pending");
        }
        assignment.setStatus(AssignmentStatus.DECLINED);
        assignment.setDeclineReason(reason);
        assignment.setDeclinedAt(Instant.now());
        assignmentRepository.save(assignment);
        try {
            User developer = userRepository.findById(developerId).orElse(null);
            String developerName = developer != null
                    ? (developer.getFirstName() + " " + developer.getLastName()).trim()
                    : "Developer";
            notificationService.createNotification(
                    assignment.getManagerId(),
                    NotificationType.ASSIGNMENT_DECLINED,
                    "Assignment declined",
                    developerName + " declined: " + (reason != null ? reason : "No reason provided"),
                    null);
        } catch (Exception e) {
            log.warn("Failed to send assignment declined notification: {}", e.getMessage());
        }
        log.info("Assignment {} declined by developer {}", assignmentId, developerId);
        return toSingleResponse(assignment);
    }

    public AssignmentResponse completeAssignment(UUID assignmentId, UUID managerId,
                                                 String outcomeSummary, Integer performanceRating) {
        Assignment assignment = findAssignment(assignmentId);
        if (!assignment.getManagerId().equals(managerId)) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED,
                    "Only the assigning manager can complete the assignment");
        }
        if (assignment.getStatus() != AssignmentStatus.ACCEPTED
                && assignment.getStatus() != AssignmentStatus.IN_PROGRESS) {
            throw new BusinessException(ErrorCode.BUSINESS_RULE_VIOLATION,
                    "Assignment must be ACCEPTED or IN_PROGRESS to complete");
        }
        assignment.setStatus(AssignmentStatus.COMPLETED);
        assignment.setCompletedAt(Instant.now());
        assignment.setOutcomeSummary(outcomeSummary);
        assignment.setPerformanceRating(performanceRating);
        assignmentRepository.save(assignment);

        try {
            notificationService.createNotification(
                    assignment.getDeveloperId(),
                    NotificationType.ASSIGNMENT_COMPLETED,
                    "Assignment completed",
                    "Your assignment for '" + assignment.getTask().getTitle()
                            + "' has been marked complete",
                    null);
        } catch (Exception e) {
            log.warn("Failed to send assignment completed notification: {}", e.getMessage());
        }

        Task task = assignment.getTask();
        task.setStatus(TaskStatus.COMPLETED);
        taskRepository.save(task);
        recalculateBandwidth(assignment.getDeveloperId());
        log.info("Assignment {} completed by manager {}", assignmentId, managerId);
        return toSingleResponse(assignment);
    }

    public AssignmentResponse cancelAssignment(UUID assignmentId, UUID managerId, String reason) {
        Assignment assignment = findAssignment(assignmentId);
        if (!assignment.getManagerId().equals(managerId)) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED,
                    "Only the assigning manager can cancel the assignment");
        }
        assignment.setStatus(AssignmentStatus.CANCELLED);
        assignment.setCancelledAt(Instant.now());
        assignmentRepository.save(assignment);

        try {
            notificationService.createNotification(
                    assignment.getDeveloperId(),
                    NotificationType.ASSIGNMENT_CANCELLED,
                    "Assignment cancelled",
                    "Your assignment for '" + assignment.getTask().getTitle()
                            + "' has been cancelled",
                    null);
        } catch (Exception e) {
            log.warn("Failed to send assignment cancelled notification: {}", e.getMessage());
        }

        Task task = assignment.getTask();
        List<Assignment> taskAssignments = assignmentRepository.findByTaskId(task.getId());
        boolean hasActive = taskAssignments.stream().anyMatch(a ->
                !a.getId().equals(assignment.getId())
                        && (a.getStatus() == AssignmentStatus.PENDING
                        || a.getStatus() == AssignmentStatus.ACCEPTED
                        || a.getStatus() == AssignmentStatus.IN_PROGRESS));
        if (!hasActive) {
            task.setAssignedTo(null);
            boolean hasRecommendations =
                    !recommendationRepository.findByTaskIdOrderByRankAsc(task.getId()).isEmpty();
            task.setStatus(hasRecommendations ? TaskStatus.RECOMMENDATIONS_GENERATED : TaskStatus.OPEN);
            taskRepository.save(task);
        }
        recalculateBandwidth(assignment.getDeveloperId());
        log.info("Assignment {} cancelled by manager {}: {}", assignmentId, managerId, reason);
        return toSingleResponse(assignment);
    }

    public List<AssignmentResponse> getAssignmentsByTask(UUID taskId) {
        return toResponseList(assignmentRepository.findByTaskId(taskId));
    }

    public List<AssignmentResponse> getAssignmentsByDeveloper(UUID developerId) {
        return toResponseList(assignmentRepository.findByDeveloperId(developerId));
    }

    public List<AssignmentResponse> getAssignmentsByManager(UUID managerId) {
        return toResponseList(assignmentRepository.findByManagerId(managerId));
    }

    private void recalculateBandwidth(UUID developerId) {
        profileRepository.findByUserId(developerId).ifPresent(profile ->
                bandwidthRepository.findByProfileId(profile.getId()).ifPresent(bandwidth -> {
                    if (bandwidth.isAutoCalculated()) {
                        List<Assignment> active = assignmentRepository.findByDeveloperId(developerId).stream()
                                .filter(a -> a.getStatus() == AssignmentStatus.ACCEPTED
                                        || a.getStatus() == AssignmentStatus.IN_PROGRESS)
                                .toList();
                        double sum = active.stream()
                                .mapToDouble(a -> a.getAllocationPct() != null
                                        ? a.getAllocationPct().doubleValue() : 0.0)
                                .sum();
                        BigDecimal currentPct = BigDecimal.valueOf(Math.max(0.0, 100.0 - sum))
                                .setScale(2, RoundingMode.HALF_UP);
                        bandwidth.setCurrentPct(currentPct);
                        bandwidth.setLastCalculatedAt(Instant.now());
                        bandwidthRepository.save(bandwidth);
                        log.debug("Recalculated bandwidth for developer {}: {}%", developerId, currentPct);
                    }
                }));
    }

    private Assignment findAssignment(UUID assignmentId) {
        return assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new EntityNotFoundException("Assignment", assignmentId));
    }

    private AssignmentResponse toSingleResponse(Assignment assignment) {
        return toResponseList(List.of(assignment)).get(0);
    }

    private List<AssignmentResponse> toResponseList(List<Assignment> assignments) {
        if (assignments.isEmpty()) {
            return List.of();
        }
        Set<UUID> userIds = new HashSet<>();
        for (Assignment a : assignments) {
            if (a.getDeveloperId() != null) {
                userIds.add(a.getDeveloperId());
            }
            if (a.getManagerId() != null) {
                userIds.add(a.getManagerId());
            }
        }
        Map<UUID, User> userMap = userIds.isEmpty()
                ? Map.of()
                : userRepository.findAllById(userIds).stream()
                        .collect(Collectors.toMap(User::getId, u -> u));
        return assignments.stream()
                .map(a -> toResponse(a, userMap))
                .toList();
    }

    private AssignmentResponse toResponse(Assignment assignment, Map<UUID, User> userMap) {
        Task task = assignment.getTask();
        return new AssignmentResponse(
                assignment.getId(),
                task != null ? task.getId() : null,
                task != null ? task.getTitle() : null,
                assignment.getDeveloperId(),
                nameOf(userMap, assignment.getDeveloperId()),
                assignment.getManagerId(),
                nameOf(userMap, assignment.getManagerId()),
                assignment.getStatus() != null ? assignment.getStatus().name() : null,
                assignment.getAllocationPct() != null ? assignment.getAllocationPct().doubleValue() : 0.0,
                assignment.getMessage(),
                assignment.getDeclineReason(),
                assignment.getOutcomeSummary(),
                assignment.getPerformanceRating(),
                assignment.getAssignedAt(),
                assignment.getAcceptedAt(),
                assignment.getCompletedAt()
        );
    }

    private String nameOf(Map<UUID, User> userMap, UUID id) {
        if (id == null) {
            return null;
        }
        User user = userMap.get(id);
        if (user == null) {
            return null;
        }
        return (user.getFirstName() + " " + user.getLastName()).trim();
    }
}
