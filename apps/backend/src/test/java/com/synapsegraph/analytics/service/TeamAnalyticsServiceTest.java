package com.synapsegraph.analytics.service;

import com.synapsegraph.identity.domain.AccountStatus;
import com.synapsegraph.identity.domain.Role;
import com.synapsegraph.identity.domain.RoleName;
import com.synapsegraph.identity.domain.User;
import com.synapsegraph.identity.repository.UserRepository;
import com.synapsegraph.profile.domain.Profile;
import com.synapsegraph.profile.domain.ProficiencyLevel;
import com.synapsegraph.profile.domain.DeveloperSkill;
import com.synapsegraph.profile.domain.Skill;
import com.synapsegraph.profile.repository.BandwidthRepository;
import com.synapsegraph.profile.repository.ProfileRepository;
import com.synapsegraph.analytics.dto.TeamAnalyticsResponse;
import com.synapsegraph.analytics.dto.SkillDistributionItem;
import com.synapsegraph.analytics.dto.WorkloadItem;
import com.synapsegraph.matching.repository.AssignmentRepository;
import com.synapsegraph.matching.repository.RecommendationFeedbackRepository;
import com.synapsegraph.matching.repository.RecommendationRepository;
import com.synapsegraph.matching.repository.TaskRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.domain.PageImpl;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@DisplayName("TeamAnalyticsService")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TeamAnalyticsServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private ProfileRepository profileRepository;
    @Mock
    private BandwidthRepository bandwidthRepository;
    @Mock
    private TaskRepository taskRepository;
    @Mock
    private AssignmentRepository assignmentRepository;
    @Mock
    private RecommendationRepository recommendationRepository;
    @Mock
    private RecommendationFeedbackRepository recommendationFeedbackRepository;

    @InjectMocks
    private TeamAnalyticsService teamAnalyticsService;

    private User developerUser(String firstName, String lastName) {
        User user = User.builder().build();
        user.setId(UUID.randomUUID());
        user.setEmail(firstName.toLowerCase() + "@example.com");
        user.setFirstName(firstName);
        user.setLastName(lastName);
        user.setStatus(AccountStatus.ACTIVE);
        Role devRole = Role.builder().build();
        devRole.setId(UUID.randomUUID());
        devRole.setName(RoleName.DEVELOPER);
        Set<Role> roles = new HashSet<>();
        roles.add(devRole);
        user.setRoles(roles);
        return user;
    }

    private Profile profileFor(User user, String title, double completeness) {
        Profile profile = Profile.builder().build();
        profile.setId(UUID.randomUUID());
        profile.setUser(user);
        profile.setTitle(title);
        profile.setBio("Bio for " + user.getFirstName());
        profile.setCompletenessPct(BigDecimal.valueOf(completeness));
        profile.setDeveloperSkills(new HashSet<>());
        profile.setDeveloperInterests(new HashSet<>());
        profile.setProjects(new HashSet<>());
        profile.setCareerGoals(new HashSet<>());
        profile.setAvailabilityWindows(new HashSet<>());
        return profile;
    }

    private DeveloperSkill devSkill(Profile profile, Skill skill, ProficiencyLevel proficiency) {
        DeveloperSkill ds = DeveloperSkill.builder().build();
        ds.setId(UUID.randomUUID());
        ds.setProfile(profile);
        ds.setSkill(skill);
        ds.setProficiency(proficiency);
        return ds;
    }

    @Nested
    @DisplayName("getTeamAnalytics()")
    class GetTeamAnalytics {

        @Test
        @DisplayName("should return correct aggregates for team of 2 developers")
        void shouldReturnCorrectAggregates() {
            // Given
            User dev1 = developerUser("Alice", "Smith");
            User dev2 = developerUser("Bob", "Jones");
            Profile profile1 = profileFor(dev1, "Senior Engineer", 80.0);
            Profile profile2 = profileFor(dev2, "Junior Engineer", 50.0);

            com.synapsegraph.profile.domain.Bandwidth bw1 = com.synapsegraph.profile.domain.Bandwidth.builder().build();
            bw1.setId(UUID.randomUUID());
            bw1.setProfile(profile1);
            bw1.setCurrentPct(BigDecimal.valueOf(60.0));

            com.synapsegraph.profile.domain.Bandwidth bw2 = com.synapsegraph.profile.domain.Bandwidth.builder().build();
            bw2.setId(UUID.randomUUID());
            bw2.setProfile(profile2);
            bw2.setCurrentPct(BigDecimal.valueOf(100.0));

            when(userRepository.findByRoleName(RoleName.DEVELOPER))
                .thenReturn(List.of(dev1, dev2));
            when(profileRepository.findByUserId(dev1.getId()))
                .thenReturn(Optional.of(profile1));
            when(profileRepository.findByUserId(dev2.getId()))
                .thenReturn(Optional.of(profile2));
            when(bandwidthRepository.findByProfileId(profile1.getId()))
                .thenReturn(Optional.of(bw1));
            when(bandwidthRepository.findByProfileId(profile2.getId()))
                .thenReturn(Optional.of(bw2));
            when(taskRepository.findByCreatedBy(any(), any()))
                .thenReturn(new PageImpl<>(List.of()));
            when(assignmentRepository.findByManagerId(any()))
                .thenReturn(List.of());

            // When
            TeamAnalyticsResponse response = teamAnalyticsService.getTeamAnalytics(UUID.randomUUID());

            // Then
            assertThat(response.totalMembers()).isEqualTo(2);
            assertThat(response.avgCompleteness()).isEqualTo(65.0);
            assertThat(response.avgBandwidth()).isEqualTo(80.0);
            assertThat(response.members()).hasSize(2);
            assertThat(response.activeTasks()).isEqualTo(0);
            assertThat(response.pendingAssignments()).isEqualTo(0);
        }

        @Test
        @DisplayName("should handle developers without profiles gracefully")
        void shouldHandleMissingProfiles() {
            // Given
            User dev1 = developerUser("Alice", "Smith");
            when(userRepository.findByRoleName(RoleName.DEVELOPER))
                .thenReturn(List.of(dev1));
            when(profileRepository.findByUserId(dev1.getId()))
                .thenReturn(Optional.empty());
            when(bandwidthRepository.findByProfileId(any()))
                .thenReturn(Optional.empty());
            when(taskRepository.findByCreatedBy(any(), any()))
                .thenReturn(new PageImpl<>(List.of()));
            when(assignmentRepository.findByManagerId(any()))
                .thenReturn(List.of());

            // When
            TeamAnalyticsResponse response = teamAnalyticsService.getTeamAnalytics(UUID.randomUUID());

            // Then
            assertThat(response.totalMembers()).isEqualTo(1);
            assertThat(response.avgCompleteness()).isEqualTo(0.0);
            assertThat(response.members()).hasSize(1);
        }
    }

    @Nested
    @DisplayName("getWorkloadDistribution()")
    class GetWorkloadDistribution {

        @Test
        @DisplayName("should sort by bandwidth ascending (most loaded first)")
        void shouldSortByBandwidthAscending() {
            // Given
            User dev1 = developerUser("Alice", "Smith");
            User dev2 = developerUser("Bob", "Jones");
            User dev3 = developerUser("Charlie", "Brown");
            Profile p1 = profileFor(dev1, "Engineer", 80.0);
            Profile p2 = profileFor(dev2, "Engineer", 80.0);
            Profile p3 = profileFor(dev3, "Engineer", 80.0);

            com.synapsegraph.profile.domain.Bandwidth bw1 = com.synapsegraph.profile.domain.Bandwidth.builder().build();
            bw1.setProfile(p1);
            bw1.setCurrentPct(BigDecimal.valueOf(10.0));

            com.synapsegraph.profile.domain.Bandwidth bw2 = com.synapsegraph.profile.domain.Bandwidth.builder().build();
            bw2.setProfile(p2);
            bw2.setCurrentPct(BigDecimal.valueOf(50.0));

            com.synapsegraph.profile.domain.Bandwidth bw3 = com.synapsegraph.profile.domain.Bandwidth.builder().build();
            bw3.setProfile(p3);
            bw3.setCurrentPct(BigDecimal.valueOf(100.0));

            when(userRepository.findByRoleName(RoleName.DEVELOPER))
                .thenReturn(List.of(dev1, dev2, dev3));
            when(profileRepository.findByUserId(dev1.getId()))
                .thenReturn(Optional.of(p1));
            when(profileRepository.findByUserId(dev2.getId()))
                .thenReturn(Optional.of(p2));
            when(profileRepository.findByUserId(dev3.getId()))
                .thenReturn(Optional.of(p3));
            when(bandwidthRepository.findByProfileId(p1.getId()))
                .thenReturn(Optional.of(bw1));
            when(bandwidthRepository.findByProfileId(p2.getId()))
                .thenReturn(Optional.of(bw2));
            when(bandwidthRepository.findByProfileId(p3.getId()))
                .thenReturn(Optional.of(bw3));
            when(assignmentRepository.findByDeveloperId(any()))
                .thenReturn(List.of());

            // When
            List<WorkloadItem> result = teamAnalyticsService.getWorkloadDistribution(UUID.randomUUID());

            // Then
            assertThat(result).hasSize(3);
            assertThat(result.get(0).firstName()).isEqualTo("Alice");
            assertThat(result.get(0).bandwidthPct()).isEqualTo(10.0);
            assertThat(result.get(1).firstName()).isEqualTo("Bob");
            assertThat(result.get(1).bandwidthPct()).isEqualTo(50.0);
            assertThat(result.get(2).firstName()).isEqualTo("Charlie");
            assertThat(result.get(2).bandwidthPct()).isEqualTo(100.0);
        }
    }

    @Nested
    @DisplayName("getSkillDistribution()")
    class GetSkillDistribution {

        @Test
        @DisplayName("should aggregate skills across developers")
        void shouldAggregateSkills() {
            // Given
            User dev1 = developerUser("Alice", "Smith");
            User dev2 = developerUser("Bob", "Jones");
            Profile p1 = profileFor(dev1, "Engineer", 80.0);
            Profile p2 = profileFor(dev2, "Engineer", 80.0);

            Skill javaSkill = Skill.builder().build();
            javaSkill.setId(UUID.randomUUID());
            javaSkill.setName("Java");
            javaSkill.setCategory("Backend");

            Skill pythonSkill = Skill.builder().build();
            pythonSkill.setId(UUID.randomUUID());
            pythonSkill.setName("Python");
            pythonSkill.setCategory("Backend");

            p1.setDeveloperSkills(new HashSet<>());
            p1.getDeveloperSkills().add(devSkill(p1, javaSkill, ProficiencyLevel.EXPERT));
            p1.getDeveloperSkills().add(devSkill(p1, pythonSkill, ProficiencyLevel.INTERMEDIATE));

            p2.setDeveloperSkills(new HashSet<>());
            p2.getDeveloperSkills().add(devSkill(p2, javaSkill, ProficiencyLevel.ADVANCED));

            when(userRepository.findByRoleName(RoleName.DEVELOPER))
                .thenReturn(List.of(dev1, dev2));
            when(profileRepository.findByUserId(dev1.getId()))
                .thenReturn(Optional.of(p1));
            when(profileRepository.findByUserId(dev2.getId()))
                .thenReturn(Optional.of(p2));
            when(bandwidthRepository.findByProfileId(any()))
                .thenReturn(Optional.empty());

            // When
            List<SkillDistributionItem> result = teamAnalyticsService.getSkillDistribution(UUID.randomUUID());

            // Then
            assertThat(result).hasSize(2);
            SkillDistributionItem javaDist = result.stream()
                .filter(s -> s.skillName().equals("Java"))
                .findFirst().orElseThrow();
            assertThat(javaDist.developerCount()).isEqualTo(2);
            assertThat(javaDist.category()).isEqualTo("Backend");

            SkillDistributionItem pythonDist = result.stream()
                .filter(s -> s.skillName().equals("Python"))
                .findFirst().orElseThrow();
            assertThat(pythonDist.developerCount()).isEqualTo(1);
        }
    }
}
