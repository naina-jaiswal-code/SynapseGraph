package com.synapsegraph.analytics.service;

import com.synapsegraph.analytics.dto.DeveloperSelfAnalytics;
import com.synapsegraph.analytics.dto.OrgAnalyticsResponse;
import com.synapsegraph.analytics.dto.SkillGapItem;
import com.synapsegraph.identity.domain.RoleName;
import com.synapsegraph.identity.domain.User;
import com.synapsegraph.identity.repository.UserRepository;
import com.synapsegraph.matching.domain.AssignmentStatus;
import com.synapsegraph.matching.domain.TaskStatus;
import com.synapsegraph.matching.repository.AssignmentRepository;
import com.synapsegraph.matching.repository.RecommendationRepository;
import com.synapsegraph.matching.repository.TaskRepository;
import com.synapsegraph.profile.domain.DeveloperSkill;
import com.synapsegraph.profile.domain.Profile;
import com.synapsegraph.profile.domain.Skill;
import com.synapsegraph.profile.repository.ProfileRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class OrgAnalyticsService {

    private static final Logger log = LoggerFactory.getLogger(OrgAnalyticsService.class);

    private static final Set<TaskStatus> ACTIVE_TASK_STATUSES = Set.of(
            TaskStatus.OPEN,
            TaskStatus.RECOMMENDATIONS_GENERATED,
            TaskStatus.ASSIGNED,
            TaskStatus.IN_PROGRESS
    );

    private final UserRepository userRepository;
    private final ProfileRepository profileRepository;
    private final TaskRepository taskRepository;
    private final AssignmentRepository assignmentRepository;
    private final RecommendationRepository recommendationRepository;

    public OrgAnalyticsService(UserRepository userRepository,
                               ProfileRepository profileRepository,
                               TaskRepository taskRepository,
                               AssignmentRepository assignmentRepository,
                               RecommendationRepository recommendationRepository) {
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
        this.taskRepository = taskRepository;
        this.assignmentRepository = assignmentRepository;
        this.recommendationRepository = recommendationRepository;
    }

    public OrgAnalyticsResponse getOrgAnalytics() {
        log.debug("Building org-wide analytics");

        int totalDevelopers = userRepository.findByRoleName(RoleName.DEVELOPER).size();
        int totalManagers = userRepository.findByRoleName(RoleName.MANAGER).size();
        int totalAdmins = userRepository.findByRoleName(RoleName.ADMIN).size();

        double avgProfileCompleteness = profileRepository.findAll().stream()
                .filter(p -> p.getCompletenessPct() != null)
                .mapToDouble(p -> p.getCompletenessPct().doubleValue())
                .average()
                .orElse(0.0);

        int totalTasks = (int) taskRepository.count();

        int activeTasks = ACTIVE_TASK_STATUSES.stream()
                .mapToInt(status -> (int) taskRepository
                        .findByStatus(status, PageRequest.of(0, 1))
                        .getTotalElements())
                .sum();

        int totalAssignments = (int) assignmentRepository.count();
        int completedAssignments = (int) assignmentRepository.findAll().stream()
                .filter(a -> a.getStatus() == AssignmentStatus.COMPLETED)
                .count();

        return new OrgAnalyticsResponse(
                totalDevelopers,
                totalManagers,
                totalAdmins,
                round2(avgProfileCompleteness),
                totalTasks,
                activeTasks,
                totalAssignments,
                completedAssignments
        );
    }

    public List<SkillGapItem> getSkillGaps() {
        log.debug("Calculating skill gaps across organization");

        // TODO: cross-reference task requirements to compute requiredCount and gap.
        // For now, return developer skill distribution with availableCount only.
        List<User> developers = userRepository.findByRoleName(RoleName.DEVELOPER);
        Map<String, Integer> skillCounts = new LinkedHashMap<>();

        for (User dev : developers) {
            Optional<Profile> profileOpt = profileRepository.findByUserId(dev.getId());
            if (profileOpt.isEmpty()) {
                continue;
            }
            Set<DeveloperSkill> skills = profileOpt.get().getDeveloperSkills();
            if (skills == null) {
                continue;
            }
            for (DeveloperSkill ds : skills) {
                Skill skill = ds.getSkill();
                if (skill == null || skill.getName() == null) {
                    continue;
                }
                skillCounts.merge(skill.getName(), 1, Integer::sum);
            }
        }

        return skillCounts.entrySet().stream()
                .map(e -> new SkillGapItem(e.getKey(), 0, e.getValue(), 0))
                .sorted(Comparator.comparingInt(SkillGapItem::availableCount).reversed())
                .toList();
    }

    public DeveloperSelfAnalytics getDeveloperSelfAnalytics(UUID developerId) {
        log.debug("Building self-analytics for developer {}", developerId);

        double profileCompletenessPct = profileRepository.findByUserId(developerId)
                .filter(p -> p.getCompletenessPct() != null)
                .map(p -> p.getCompletenessPct().doubleValue())
                .orElse(0.0);

        var assignments = assignmentRepository.findByDeveloperId(developerId);
        int totalAssignments = assignments.size();
        int activeAssignments = (int) assignments.stream()
                .filter(a -> a.getStatus() == AssignmentStatus.ACCEPTED
                        || a.getStatus() == AssignmentStatus.IN_PROGRESS)
                .count();
        int completedAssignments = (int) assignments.stream()
                .filter(a -> a.getStatus() == AssignmentStatus.COMPLETED)
                .count();

        // TODO: compute recommendationMatchRate from recommendation feedback data
        double recommendationMatchRate = 0.0;

        return new DeveloperSelfAnalytics(
                round2(profileCompletenessPct),
                totalAssignments,
                activeAssignments,
                completedAssignments,
                recommendationMatchRate
        );
    }

    private double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
