package com.synapsegraph.analytics.service;

import com.synapsegraph.analytics.dto.AssignmentHistoryItem;
import com.synapsegraph.analytics.dto.RecommendationEffectivenessResponse;
import com.synapsegraph.analytics.dto.SkillDistributionItem;
import com.synapsegraph.analytics.dto.TeamAnalyticsResponse;
import com.synapsegraph.analytics.dto.TeamMemberSummary;
import com.synapsegraph.analytics.dto.WorkloadItem;
import com.synapsegraph.common.dto.PageResponse;
import com.synapsegraph.identity.domain.RoleName;
import com.synapsegraph.identity.domain.User;
import com.synapsegraph.identity.repository.UserRepository;
import com.synapsegraph.matching.domain.Assignment;
import com.synapsegraph.matching.domain.AssignmentStatus;
import com.synapsegraph.matching.domain.Recommendation;
import com.synapsegraph.matching.domain.RecommendationStatus;
import com.synapsegraph.matching.domain.Task;
import com.synapsegraph.matching.domain.TaskStatus;
import com.synapsegraph.matching.repository.AssignmentRepository;
import com.synapsegraph.matching.repository.RecommendationFeedbackRepository;
import com.synapsegraph.matching.repository.RecommendationRepository;
import com.synapsegraph.matching.repository.TaskRepository;
import com.synapsegraph.profile.domain.DeveloperSkill;
import com.synapsegraph.profile.domain.ProficiencyLevel;
import com.synapsegraph.profile.domain.Profile;
import com.synapsegraph.profile.domain.Skill;
import com.synapsegraph.profile.repository.BandwidthRepository;
import com.synapsegraph.profile.repository.ProfileRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

@Service
@Transactional(readOnly = true)
public class TeamAnalyticsService {

    private static final Logger log = LoggerFactory.getLogger(TeamAnalyticsService.class);

    private static final Set<TaskStatus> ACTIVE_TASK_STATUSES = Set.of(
            TaskStatus.OPEN,
            TaskStatus.RECOMMENDATIONS_GENERATED,
            TaskStatus.ASSIGNED,
            TaskStatus.IN_PROGRESS
    );

    private final UserRepository userRepository;
    private final ProfileRepository profileRepository;
    private final BandwidthRepository bandwidthRepository;
    private final TaskRepository taskRepository;
    private final AssignmentRepository assignmentRepository;
    private final RecommendationRepository recommendationRepository;
    private final RecommendationFeedbackRepository recommendationFeedbackRepository;

    public TeamAnalyticsService(UserRepository userRepository,
                                ProfileRepository profileRepository,
                                BandwidthRepository bandwidthRepository,
                                TaskRepository taskRepository,
                                AssignmentRepository assignmentRepository,
                                RecommendationRepository recommendationRepository,
                                RecommendationFeedbackRepository recommendationFeedbackRepository) {
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
        this.bandwidthRepository = bandwidthRepository;
        this.taskRepository = taskRepository;
        this.assignmentRepository = assignmentRepository;
        this.recommendationRepository = recommendationRepository;
        this.recommendationFeedbackRepository = recommendationFeedbackRepository;
    }

    public TeamAnalyticsResponse getTeamAnalytics(UUID managerId) {
        log.debug("Building team analytics for manager {}", managerId);
        List<User> developers = userRepository.findByRoleName(RoleName.DEVELOPER);
        List<TeamMemberSummary> members = buildMemberSummaries(developers);

        double avgCompleteness = members.stream()
                .mapToDouble(TeamMemberSummary::completenessPct)
                .average()
                .orElse(0.0);
        double avgBandwidth = members.stream()
                .mapToDouble(TeamMemberSummary::bandwidthPct)
                .average()
                .orElse(0.0);

        List<Task> managerTasks = taskRepository
                .findByCreatedBy(managerId, PageRequest.of(0, Integer.MAX_VALUE))
                .getContent();
        int activeTasks = (int) managerTasks.stream()
                .filter(t -> ACTIVE_TASK_STATUSES.contains(t.getStatus()))
                .count();

        List<Assignment> managerAssignments = assignmentRepository.findByManagerId(managerId);
        int pendingAssignments = (int) managerAssignments.stream()
                .filter(a -> a.getStatus() == AssignmentStatus.PENDING)
                .count();
        int completedAssignments = (int) managerAssignments.stream()
                .filter(a -> a.getStatus() == AssignmentStatus.COMPLETED)
                .count();

        return new TeamAnalyticsResponse(
                members.size(),
                activeTasks,
                pendingAssignments,
                completedAssignments,
                round2(avgCompleteness),
                round2(avgBandwidth),
                members
        );
    }

    public PageResponse<TeamMemberSummary> getTeamMembers(UUID managerId,
                                                          String search,
                                                          String skillFilter,
                                                          String availabilityFilter,
                                                          Pageable pageable) {
        log.debug("Fetching team members for manager {} with filters: search={}, skill={}, availability={}",
                managerId, search, skillFilter, availabilityFilter);

        List<User> developers = userRepository.findByRoleName(RoleName.DEVELOPER);
        Stream<TeamMemberSummary> stream = buildMemberSummaries(developers).stream();

        if (search != null && !search.isBlank()) {
            String q = search.toLowerCase(Locale.ROOT);
            stream = stream.filter(m ->
                    (m.firstName() != null && m.firstName().toLowerCase(Locale.ROOT).contains(q))
                            || (m.lastName() != null && m.lastName().toLowerCase(Locale.ROOT).contains(q))
                            || (m.title() != null && m.title().toLowerCase(Locale.ROOT).contains(q)));
        }

        if (skillFilter != null && !skillFilter.isBlank()) {
            String s = skillFilter.toLowerCase(Locale.ROOT);
            stream = stream.filter(m -> m.topSkills().stream()
                    .anyMatch(skill -> skill.toLowerCase(Locale.ROOT).contains(s)));
        }

        if (availabilityFilter != null && !availabilityFilter.isBlank()) {
            stream = stream.filter(m -> availabilityFilter.equalsIgnoreCase(m.availability()));
        }

        List<TeamMemberSummary> filtered = stream.toList();

        int start = (int) Math.min(pageable.getOffset(), filtered.size());
        int end = Math.min(start + pageable.getPageSize(), filtered.size());
        List<TeamMemberSummary> pageContent = filtered.subList(start, end);

        Page<TeamMemberSummary> page = new PageImpl<>(pageContent, pageable, filtered.size());
        return PageResponse.from(page);
    }

    public List<SkillDistributionItem> getSkillDistribution(UUID managerId) {
        log.debug("Calculating skill distribution for manager {}", managerId);
        List<User> developers = userRepository.findByRoleName(RoleName.DEVELOPER);

        Map<String, SkillAggregate> aggregates = new LinkedHashMap<>();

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
                String category = skill.getCategory() != null ? skill.getCategory() : "Uncategorized";
                SkillAggregate agg = aggregates.computeIfAbsent(
                        skill.getName(), k -> new SkillAggregate(skill.getName(), category));
                agg.addProficiency(ds.getProficiency());
            }
        }

        return aggregates.values().stream()
                .map(a -> new SkillDistributionItem(a.name, a.category, a.count, a.mostCommonProficiency()))
                .sorted(Comparator.comparingInt(SkillDistributionItem::developerCount).reversed())
                .toList();
    }

    public List<WorkloadItem> getWorkloadDistribution(UUID managerId) {
        log.debug("Calculating workload distribution for manager {}", managerId);
        List<User> developers = userRepository.findByRoleName(RoleName.DEVELOPER);
        List<WorkloadItem> items = new ArrayList<>();

        for (User dev : developers) {
            Optional<Profile> profileOpt = profileRepository.findByUserId(dev.getId());
            double bandwidthPct = 0.0;
            if (profileOpt.isPresent()) {
                Profile profile = profileOpt.get();
                bandwidthPct = bandwidthRepository.findByProfileId(profile.getId())
                        .map(bw -> bw.getCurrentPct() != null ? bw.getCurrentPct().doubleValue() : 0.0)
                        .orElse(0.0);
            }
            int activeAssignments = (int) assignmentRepository
                    .findByDeveloperId(dev.getId())
                    .stream()
                    .filter(a -> a.getStatus() == AssignmentStatus.ACCEPTED
                            || a.getStatus() == AssignmentStatus.IN_PROGRESS)
                    .count();
            items.add(new WorkloadItem(
                    dev.getId(),
                    dev.getFirstName(),
                    dev.getLastName(),
                    bandwidthPct,
                    activeAssignments,
                    determineAvailability(bandwidthPct)
            ));
        }

        items.sort(Comparator.comparingDouble(WorkloadItem::bandwidthPct));
        return items;
    }

    public List<AssignmentHistoryItem> getAssignmentHistory(UUID managerId) {
        log.debug("Fetching assignment history for manager {}", managerId);
        List<Assignment> assignments = assignmentRepository.findByManagerId(managerId);

        List<AssignmentHistoryItem> items = new ArrayList<>();
        for (Assignment assignment : assignments) {
            String taskTitle = assignment.getTask() != null ? assignment.getTask().getTitle() : "Unknown Task";
            String developerName = userRepository.findById(assignment.getDeveloperId())
                    .map(u -> {
                        String name = "";
                        if (u.getFirstName() != null) {
                            name = u.getFirstName();
                        }
                        if (u.getLastName() != null) {
                            name = name.isEmpty() ? u.getLastName() : name + " " + u.getLastName();
                        }
                        return name.isEmpty() ? u.getEmail() : name;
                    })
                    .orElse("Unknown Developer");

            items.add(new AssignmentHistoryItem(
                    assignment.getId(),
                    taskTitle,
                    developerName,
                    assignment.getStatus().name(),
                    assignment.getAllocationPct() != null
                            ? assignment.getAllocationPct().doubleValue() : 0.0,
                    assignment.getAssignedAt()
            ));
        }

        items.sort(Comparator.comparing(AssignmentHistoryItem::assignedAt).reversed());
        return items;
    }

    public RecommendationEffectivenessResponse getRecommendationEffectiveness(UUID managerId) {
        log.debug("Calculating recommendation effectiveness for manager {}", managerId);

        List<Task> tasks = taskRepository
                .findByCreatedBy(managerId, PageRequest.of(0, Integer.MAX_VALUE))
                .getContent();

        List<Recommendation> allRecommendations = new ArrayList<>();
        for (Task task : tasks) {
            allRecommendations.addAll(recommendationRepository.findByTaskIdOrderByRankAsc(task.getId()));
        }

        int total = allRecommendations.size();
        if (total == 0) {
            return new RecommendationEffectivenessResponse(0, 0.0, 0.0, 0.0);
        }

        long top1Accepted = allRecommendations.stream()
                .filter(r -> r.getRank() == 1 && r.getStatus() == RecommendationStatus.ACCEPTED)
                .count();

        long top3Accepted = allRecommendations.stream()
                .filter(r -> r.getRank() <= 3 && r.getStatus() == RecommendationStatus.ACCEPTED)
                .count();

        long overridden = allRecommendations.stream()
                .filter(r -> r.getStatus() == RecommendationStatus.OVERRIDDEN)
                .count();

        return new RecommendationEffectivenessResponse(
                total,
                round2((double) top1Accepted / total * 100),
                round2((double) top3Accepted / total * 100),
                round2((double) overridden / total * 100)
        );
    }

    private List<TeamMemberSummary> buildMemberSummaries(List<User> developers) {
        List<TeamMemberSummary> members = new ArrayList<>();
        for (User dev : developers) {
            Optional<Profile> profileOpt = profileRepository.findByUserId(dev.getId());
            if (profileOpt.isEmpty()) {
                members.add(new TeamMemberSummary(
                        dev.getId(),
                        dev.getFirstName(),
                        dev.getLastName(),
                        null,
                        0.0,
                        List.of(),
                        0.0,
                        determineAvailability(null)
                ));
                continue;
            }
            Profile profile = profileOpt.get();
            double bandwidthPct = bandwidthRepository.findByProfileId(profile.getId())
                    .map(bw -> bw.getCurrentPct() != null ? bw.getCurrentPct().doubleValue() : 0.0)
                    .orElse(0.0);
            double completeness = profile.getCompletenessPct() != null
                    ? profile.getCompletenessPct().doubleValue() : 0.0;
            members.add(new TeamMemberSummary(
                    dev.getId(),
                    dev.getFirstName(),
                    dev.getLastName(),
                    profile.getTitle(),
                    bandwidthPct,
                    getTopSkills(profile, 5),
                    completeness,
                    determineAvailability(bandwidthPct)
            ));
        }
        return members;
    }

    private String determineAvailability(Double bandwidthPct) {
        if (bandwidthPct == null || bandwidthPct == 0.0) {
            return "UNAVAILABLE";
        }
        if (bandwidthPct < 20.0) {
            return "LOW";
        }
        return "AVAILABLE";
    }

    private List<String> getTopSkills(Profile profile, int limit) {
        Set<DeveloperSkill> skills = profile.getDeveloperSkills();
        if (skills == null || skills.isEmpty()) {
            return List.of();
        }
        return skills.stream()
                .filter(ds -> ds.getSkill() != null)
                .sorted(Comparator.comparing(
                        (DeveloperSkill ds) -> ds.getProficiency() != null
                                ? ds.getProficiency().getNumericValue() : 0).reversed())
                .map(ds -> ds.getSkill().getName())
                .limit(limit)
                .toList();
    }

    private double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private static final class SkillAggregate {
        final String name;
        final String category;
        int count;
        final Map<ProficiencyLevel, Integer> proficiencyCounts = new EnumMap<>(ProficiencyLevel.class);

        SkillAggregate(String name, String category) {
            this.name = name;
            this.category = category;
        }

        void addProficiency(ProficiencyLevel level) {
            count++;
            if (level != null) {
                proficiencyCounts.merge(level, 1, Integer::sum);
            }
        }

        String mostCommonProficiency() {
            if (proficiencyCounts.isEmpty()) {
                return "UNKNOWN";
            }
            return proficiencyCounts.entrySet().stream()
                    .max(Map.Entry.comparingByValue())
                    .map(Map.Entry::getKey)
                    .map(Enum::name)
                    .orElse("UNKNOWN");
        }
    }
}
