package com.synapsegraph.matching.service;

import com.synapsegraph.common.dto.PageResponse;
import com.synapsegraph.common.exception.BusinessException;
import com.synapsegraph.common.exception.EntityNotFoundException;
import com.synapsegraph.common.exception.ErrorCode;
import com.synapsegraph.identity.repository.UserRepository;
import com.synapsegraph.integration.repository.IntegrationRepository;
import com.synapsegraph.integration.domain.Integration;
import com.synapsegraph.integration.domain.IntegrationProvider;
import com.synapsegraph.integration.service.GithubIntegrationService;
import com.synapsegraph.matching.domain.Task;
import com.synapsegraph.matching.domain.TaskComplexity;
import com.synapsegraph.matching.domain.TaskRequirement;
import com.synapsegraph.matching.domain.TaskStatus;
import com.synapsegraph.matching.dto.TaskRequest;
import com.synapsegraph.matching.dto.TaskRequirementRequest;
import com.synapsegraph.matching.dto.TaskRequirementResponse;
import com.synapsegraph.matching.dto.TaskResponse;
import com.synapsegraph.matching.repository.TaskRequirementRepository;
import com.synapsegraph.matching.repository.TaskRepository;
import com.synapsegraph.profile.domain.ProficiencyLevel;
import com.synapsegraph.profile.domain.Skill;
import com.synapsegraph.profile.repository.SkillRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class TaskService {

    private static final Logger log = LoggerFactory.getLogger(TaskService.class);

    private final TaskRepository taskRepository;
    private final TaskRequirementRepository taskRequirementRepository;
    private final SkillRepository skillRepository;
    private final UserRepository userRepository;
    private final GithubIntegrationService githubService;
    private final IntegrationRepository integrationRepository;

    public TaskService(TaskRepository taskRepository,
                       TaskRequirementRepository taskRequirementRepository,
                       SkillRepository skillRepository,
                       UserRepository userRepository,
                       @Lazy GithubIntegrationService githubService,
                       IntegrationRepository integrationRepository) {
        this.taskRepository = taskRepository;
        this.taskRequirementRepository = taskRequirementRepository;
        this.skillRepository = skillRepository;
        this.userRepository = userRepository;
        this.githubService = githubService;
        this.integrationRepository = integrationRepository;
    }

    public TaskResponse createTask(UUID managerId, TaskRequest request) {
        Task task = Task.builder()
                .title(request.title())
                .description(request.description())
                .domain(request.domain())
                .complexity(TaskComplexity.valueOf(request.complexity()))
                .status(TaskStatus.OPEN)
                .createdBy(managerId)
                .startDate(request.startDate())
                .deadline(request.deadline())
                .estimatedDurationDays(request.estimatedDurationDays())
                .build();
        task = taskRepository.save(task);
        log.info("Task {} created by manager {}", task.getId(), managerId);
        addRequirements(task, request.requirements());

        if (request.githubRepoFullName() != null && !request.githubRepoFullName().isBlank()) {
            try {
                boolean hasGithub = integrationRepository
                        .findByUserIdAndProvider(managerId, IntegrationProvider.GITHUB)
                        .map(Integration::isConnected)
                        .orElse(false);
                if (hasGithub) {
                    String issueRef = githubService.createIssue(
                            managerId, request.githubRepoFullName(),
                            task.getTitle(), task.getDescription()
                    );
                    if (issueRef != null) {
                        task.setExternalRef(issueRef);
                        task.setExternalSource("GITHUB");
                        taskRepository.save(task);
                        log.info("GitHub issue created for task {}: {}", task.getId(), issueRef);
                    }
                }
            } catch (Exception e) {
                log.warn("Failed to create GitHub issue for task {}: {}", task.getId(), e.getMessage());
            }
        }

        return toResponse(task);
    }

    public TaskResponse updateTask(UUID taskId, UUID managerId, TaskRequest request) {
        Task task = getTaskEntity(taskId);
        if (!task.getCreatedBy().equals(managerId)) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED, "Only the task owner can update the task");
        }
        task.setTitle(request.title());
        task.setDescription(request.description());
        task.setDomain(request.domain());
        task.setComplexity(TaskComplexity.valueOf(request.complexity()));
        task.setStartDate(request.startDate());
        task.setDeadline(request.deadline());
        task.setEstimatedDurationDays(request.estimatedDurationDays());
        taskRepository.save(task);

        taskRequirementRepository.deleteByTaskId(taskId);
        addRequirements(task, request.requirements());
        log.info("Task {} updated by manager {}", taskId, managerId);
        return toResponse(task);
    }

    public void cancelTask(UUID taskId, UUID managerId, String reason) {
        Task task = getTaskEntity(taskId);
        if (!task.getCreatedBy().equals(managerId)) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED, "Only the task owner can cancel the task");
        }
        if (task.getStatus() != TaskStatus.OPEN && task.getStatus() != TaskStatus.RECOMMENDATIONS_GENERATED) {
            throw new BusinessException(ErrorCode.BUSINESS_RULE_VIOLATION,
                    "Task can only be cancelled when OPEN or RECOMMENDATIONS_GENERATED");
        }
        task.setStatus(TaskStatus.CANCELLED);
        taskRepository.save(task);
        log.info("Task {} cancelled by manager {}: {}", taskId, managerId, reason);
    }

    public TaskResponse getTask(UUID taskId) {
        return toResponse(getTaskEntity(taskId));
    }

    public PageResponse<TaskResponse> getTasksByManager(UUID managerId, Pageable pageable) {
        return PageResponse.from(taskRepository.findByCreatedBy(managerId, pageable).map(this::toResponse));
    }

    public PageResponse<TaskResponse> getTasksByDeveloper(UUID developerId, Pageable pageable) {
        return PageResponse.from(taskRepository.findByAssignedTo(developerId, pageable).map(this::toResponse));
    }

    public void assignTask(UUID taskId, UUID developerId) {
        Task task = getTaskEntity(taskId);
        task.setAssignedTo(developerId);
        task.setStatus(TaskStatus.ASSIGNED);
        taskRepository.save(task);
        log.info("Task {} assigned to developer {}", taskId, developerId);
    }

    private void addRequirements(Task task, List<TaskRequirementRequest> requirements) {
        if (requirements == null || requirements.isEmpty()) {
            return;
        }
        for (TaskRequirementRequest req : requirements) {
            Skill skill = skillRepository.findById(req.skillId())
                    .orElseThrow(() -> new EntityNotFoundException("Skill", req.skillId()));
            TaskRequirement requirement = TaskRequirement.builder()
                    .task(task)
                    .skill(skill)
                    .minProficiency(ProficiencyLevel.valueOf(req.minProficiency()))
                    .weight(req.weight() != null ? req.weight() : BigDecimal.ONE)
                    .build();
            taskRequirementRepository.save(requirement);
        }
    }

    private Task getTaskEntity(UUID taskId) {
        return taskRepository.findById(taskId)
                .orElseThrow(() -> new EntityNotFoundException("Task", taskId));
    }

    private TaskResponse toResponse(Task task) {
        List<TaskRequirementResponse> requirements = taskRequirementRepository.findByTaskId(task.getId()).stream()
                .map(this::toRequirementResponse)
                .toList();
        String recommendationStatus = (task.getStatus() == TaskStatus.OPEN
                || task.getStatus() == TaskStatus.CANCELLED)
                ? "NONE" : task.getStatus().name();
        return new TaskResponse(
                task.getId(),
                task.getTitle(),
                task.getDescription(),
                task.getDomain(),
                task.getComplexity() != null ? task.getComplexity().name() : null,
                task.getStatus() != null ? task.getStatus().name() : null,
                task.getCreatedBy(),
                task.getStartDate(),
                task.getDeadline(),
                task.getEstimatedDurationDays(),
                task.getAssignedTo(),
                requirements,
                recommendationStatus,
                task.getExternalRef(),
                task.getExternalSource(),
                task.getCreatedAt()
        );
    }

    private TaskRequirementResponse toRequirementResponse(TaskRequirement requirement) {
        return new TaskRequirementResponse(
                requirement.getId(),
                requirement.getSkill().getId(),
                requirement.getSkill().getName(),
                requirement.getMinProficiency() != null ? requirement.getMinProficiency().name() : null,
                requirement.getWeight() != null ? requirement.getWeight().doubleValue() : 0.0
        );
    }
}
