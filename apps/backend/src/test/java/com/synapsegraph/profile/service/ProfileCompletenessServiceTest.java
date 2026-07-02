package com.synapsegraph.profile.service;

import com.synapsegraph.profile.domain.Profile;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.HashSet;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("ProfileCompletenessService")
class ProfileCompletenessServiceTest {

    private final ProfileCompletenessService service = new ProfileCompletenessService();

    @Test
    @DisplayName("should return 0 when profile is completely empty")
    void shouldReturn0WhenEmpty() {
        Profile profile = Profile.builder().build();
        profile.setDeveloperSkills(new HashSet<>());
        profile.setDeveloperInterests(new HashSet<>());
        profile.setProjects(new HashSet<>());
        profile.setCareerGoals(new HashSet<>());

        double result = service.calculate(profile, false);

        assertThat(result).isEqualTo(0.0);
    }

    @Test
    @DisplayName("should return 100 when all fields are present")
    void shouldReturn100WhenComplete() {
        Profile profile = Profile.builder().build();
        profile.setBio("Experienced engineer");
        profile.setDeveloperSkills(new HashSet<>());
        profile.getDeveloperSkills().add(null); // non-empty
        profile.setDeveloperInterests(new HashSet<>());
        profile.getDeveloperInterests().add(null);
        profile.setProjects(new HashSet<>());
        profile.getProjects().add(null);
        profile.setCareerGoals(new HashSet<>());
        profile.getCareerGoals().add(null);

        double result = service.calculate(profile, true);

        assertThat(result).isEqualTo(100.0);
    }

    @Test
    @DisplayName("should return 15 when only bio is present")
    void shouldReturn15WhenOnlyBio() {
        Profile profile = Profile.builder().build();
        profile.setBio("Bio text");
        profile.setDeveloperSkills(new HashSet<>());
        profile.setDeveloperInterests(new HashSet<>());
        profile.setProjects(new HashSet<>());
        profile.setCareerGoals(new HashSet<>());

        double result = service.calculate(profile, false);

        assertThat(result).isEqualTo(15.0);
    }

    @Test
    @DisplayName("should return 40 when bio and skills are present")
    void shouldReturn40WhenBioAndSkills() {
        Profile profile = Profile.builder().build();
        profile.setBio("Bio");
        profile.setDeveloperSkills(new HashSet<>());
        profile.getDeveloperSkills().add(null);
        profile.setDeveloperInterests(new HashSet<>());
        profile.setProjects(new HashSet<>());
        profile.setCareerGoals(new HashSet<>());

        double result = service.calculate(profile, false);

        assertThat(result).isEqualTo(40.0);
    }

    @Test
    @DisplayName("should return 50 when bio, skills, and bandwidth present")
    void shouldReturn50WhenBioSkillsBandwidth() {
        Profile profile = Profile.builder().build();
        profile.setBio("Bio");
        profile.setDeveloperSkills(new HashSet<>());
        profile.getDeveloperSkills().add(null);
        profile.setDeveloperInterests(new HashSet<>());
        profile.setProjects(new HashSet<>());
        profile.setCareerGoals(new HashSet<>());

        double result = service.calculate(profile, true);

        assertThat(result).isEqualTo(50.0);
    }
}
