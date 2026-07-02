package com.synapsegraph.profile.service;

import com.synapsegraph.common.exception.BusinessException;
import com.synapsegraph.common.exception.EntityNotFoundException;
import com.synapsegraph.common.exception.ErrorCode;
import com.synapsegraph.profile.domain.Profile;
import com.synapsegraph.profile.domain.Project;
import com.synapsegraph.profile.domain.Skill;
import com.synapsegraph.profile.dto.ProjectRequest;
import com.synapsegraph.profile.dto.ProjectResponse;
import com.synapsegraph.profile.repository.ProfileRepository;
import com.synapsegraph.profile.repository.ProjectRepository;
import com.synapsegraph.profile.repository.SkillRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
@Transactional
public class ProjectService {

    private static final Logger log = LoggerFactory.getLogger(ProjectService.class);

    private final ProjectRepository projectRepository;
    private final ProfileRepository profileRepository;
    private final SkillRepository skillRepository;

    public ProjectService(ProjectRepository projectRepository,
                         ProfileRepository profileRepository,
                         SkillRepository skillRepository) {
        this.projectRepository = projectRepository;
        this.profileRepository = profileRepository;
        this.skillRepository = skillRepository;
    }

    public List<ProjectResponse> listProjects(UUID userId) {
        Profile profile = getProfileOrThrow(userId);
        return projectRepository.findByProfileId(profile.getId()).stream()
                .map(this::toProjectResponse)
                .toList();
    }

    public ProjectResponse addProject(UUID userId, ProjectRequest request) {
        Profile profile = getProfileOrThrow(userId);

        Project project = Project.builder()
                .profile(profile)
                .name(request.name())
                .description(request.description())
                .role(request.role())
                .startDate(request.startDate())
                .endDate(request.endDate())
                .outcome(request.outcome())
                .build();

        if (request.technologyIds() != null && !request.technologyIds().isEmpty()) {
            Set<Skill> technologies = new HashSet<>(skillRepository.findAllById(request.technologyIds()));
            project.setTechnologies(technologies);
        }

        project = projectRepository.save(project);
        log.info("Project {} added for user {}", project.getName(), userId);

        return toProjectResponse(project);
    }

    public ProjectResponse updateProject(UUID userId, UUID projectId, ProjectRequest request) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new EntityNotFoundException("Project", projectId));

        if (!project.getProfile().getUser().getId().equals(userId)) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED, "Project does not belong to user");
        }

        project.setName(request.name());
        project.setDescription(request.description());
        project.setRole(request.role());
        project.setStartDate(request.startDate());
        project.setEndDate(request.endDate());
        project.setOutcome(request.outcome());

        if (request.technologyIds() != null) {
            Set<Skill> technologies = new HashSet<>(skillRepository.findAllById(request.technologyIds()));
            project.setTechnologies(technologies);
        }

        projectRepository.save(project);
        log.info("Project {} updated for user {}", projectId, userId);

        return toProjectResponse(project);
    }

    public void removeProject(UUID userId, UUID projectId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new EntityNotFoundException("Project", projectId));

        if (!project.getProfile().getUser().getId().equals(userId)) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED, "Project does not belong to user");
        }

        projectRepository.delete(project);
        log.info("Project {} removed for user {}", projectId, userId);
    }

    private Profile getProfileOrThrow(UUID userId) {
        return profileRepository.findByUserId(userId)
                .orElseThrow(() -> new EntityNotFoundException("Profile", userId));
    }

    private ProjectResponse toProjectResponse(Project project) {
        List<String> techNames = Optional.ofNullable(project.getTechnologies())
                .orElse(Set.of())
                .stream()
                .map(Skill::getName)
                .toList();
        return new ProjectResponse(
                project.getId(),
                project.getName(),
                project.getDescription(),
                project.getRole(),
                project.getStartDate(),
                project.getEndDate(),
                project.getOutcome(),
                techNames
        );
    }
}
