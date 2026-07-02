package com.synapsegraph.profile.service;

import com.synapsegraph.common.exception.EntityNotFoundException;
import com.synapsegraph.identity.domain.User;
import com.synapsegraph.identity.repository.UserRepository;
import com.synapsegraph.profile.domain.AvailabilityWindow;
import com.synapsegraph.profile.domain.Bandwidth;
import com.synapsegraph.profile.domain.CareerGoal;
import com.synapsegraph.profile.domain.DeveloperSkill;
import com.synapsegraph.profile.domain.Profile;
import com.synapsegraph.profile.domain.Project;
import com.synapsegraph.profile.domain.Skill;
import com.synapsegraph.profile.dto.AvailabilityWindowResponse;
import com.synapsegraph.profile.dto.BandwidthResponse;
import com.synapsegraph.profile.dto.CareerGoalResponse;
import com.synapsegraph.profile.dto.DeveloperSkillResponse;
import com.synapsegraph.profile.dto.ProfileRequest;
import com.synapsegraph.profile.dto.ProfileResponse;
import com.synapsegraph.profile.dto.ProjectResponse;
import com.synapsegraph.profile.repository.BandwidthRepository;
import com.synapsegraph.profile.repository.ProfileRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
@Transactional
public class ProfileService {

    private static final Logger log = LoggerFactory.getLogger(ProfileService.class);

    private final ProfileRepository profileRepository;
    private final UserRepository userRepository;
    private final ProfileCompletenessService profileCompletenessService;
    private final BandwidthRepository bandwidthRepository;

    public ProfileService(ProfileRepository profileRepository,
                         UserRepository userRepository,
                         ProfileCompletenessService profileCompletenessService,
                         BandwidthRepository bandwidthRepository) {
        this.profileRepository = profileRepository;
        this.userRepository = userRepository;
        this.profileCompletenessService = profileCompletenessService;
        this.bandwidthRepository = bandwidthRepository;
    }

    public ProfileResponse getProfile(UUID userId) {
        Profile profile = profileRepository.findByUserId(userId)
                .orElseThrow(() -> new EntityNotFoundException("Profile", userId));
        return toResponse(profile);
    }

    public ProfileResponse updateProfile(UUID userId, ProfileRequest request) {
        Profile profile = getOrCreateProfile(userId);

        profile.setTitle(request.title());
        profile.setBio(request.bio());
        profile.setLocation(request.location());
        profile.setTimezone(request.timezone());
        profile.setAvatarUrl(request.avatarUrl());
        profile.setLinkedinUrl(request.linkedinUrl());
        profile.setGithubUsername(request.githubUsername());

        boolean hasBandwidth = bandwidthRepository.findByProfileId(profile.getId()).isPresent();
        double completeness = profileCompletenessService.calculate(profile, hasBandwidth);
        profile.setCompletenessPct(BigDecimal.valueOf(completeness));

        profile = profileRepository.save(profile);
        log.info("Profile updated for user {}", userId);

        return toResponse(profile);
    }

    public Profile getOrCreateProfile(UUID userId) {
        return profileRepository.findByUserId(userId)
                .orElseGet(() -> {
                    User user = userRepository.findById(userId)
                            .orElseThrow(() -> new EntityNotFoundException("User", userId));
                    Profile profile = Profile.builder()
                            .user(user)
                            .build();
                    return profileRepository.save(profile);
                });
    }

    public double getCompleteness(UUID userId) {
        Profile profile = profileRepository.findByUserId(userId)
                .orElseThrow(() -> new EntityNotFoundException("Profile", userId));
        return profile.getCompletenessPct() != null ? profile.getCompletenessPct().doubleValue() : 0.0;
    }

    private ProfileResponse toResponse(Profile profile) {
        User user = profile.getUser();

        List<DeveloperSkillResponse> skills = Optional.ofNullable(profile.getDeveloperSkills())
                .orElse(Set.of())
                .stream()
                .map(this::toDeveloperSkillResponse)
                .toList();

        List<String> interests = Optional.ofNullable(profile.getDeveloperInterests())
                .orElse(Set.of())
                .stream()
                .map(di -> di.getInterest().getName())
                .toList();

        List<ProjectResponse> projects = Optional.ofNullable(profile.getProjects())
                .orElse(Set.of())
                .stream()
                .map(this::toProjectResponse)
                .toList();

        CareerGoalResponse careerGoal = Optional.ofNullable(profile.getCareerGoals())
                .orElse(Set.of())
                .stream()
                .findFirst()
                .map(this::toCareerGoalResponse)
                .orElse(null);

        BandwidthResponse bandwidth = bandwidthRepository.findByProfileId(profile.getId())
                .map(this::toBandwidthResponse)
                .orElse(null);

        List<AvailabilityWindowResponse> availabilityWindows = Optional.ofNullable(profile.getAvailabilityWindows())
                .orElse(Set.of())
                .stream()
                .map(this::toAvailabilityWindowResponse)
                .toList();

        return new ProfileResponse(
                user.getId(),
                user.getFirstName(),
                user.getLastName(),
                profile.getTitle(),
                profile.getBio(),
                profile.getLocation(),
                profile.getTimezone(),
                profile.getAvatarUrl(),
                profile.getLinkedinUrl(),
                profile.getGithubUsername(),
                profile.getCompletenessPct() != null ? profile.getCompletenessPct().doubleValue() : 0.0,
                skills,
                interests,
                projects,
                careerGoal,
                bandwidth,
                availabilityWindows
        );
    }

    private DeveloperSkillResponse toDeveloperSkillResponse(DeveloperSkill ds) {
        Skill skill = ds.getSkill();
        return new DeveloperSkillResponse(
                ds.getId(),
                skill.getId(),
                skill.getName(),
                skill.getCategory(),
                ds.getProficiency().name(),
                ds.getYearsExperience(),
                ds.getLastUsedAt()
        );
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

    private CareerGoalResponse toCareerGoalResponse(CareerGoal cg) {
        return new CareerGoalResponse(
                cg.getId(),
                cg.getTargetRole(),
                cg.getDesiredSkills() != null ? cg.getDesiredSkills() : List.of(),
                cg.getGrowthAreas() != null ? cg.getGrowthAreas() : List.of(),
                cg.getNotes()
        );
    }

    private BandwidthResponse toBandwidthResponse(Bandwidth bw) {
        return new BandwidthResponse(
                bw.getId(),
                bw.getCurrentPct() != null ? bw.getCurrentPct().doubleValue() : 0.0,
                bw.isAutoCalculated(),
                bw.isManuallyOverridden(),
                bw.getLastCalculatedAt()
        );
    }

    private AvailabilityWindowResponse toAvailabilityWindowResponse(AvailabilityWindow aw) {
        return new AvailabilityWindowResponse(
                aw.getId(),
                aw.getStartDate(),
                aw.getEndDate(),
                aw.getReason()
        );
    }
}
