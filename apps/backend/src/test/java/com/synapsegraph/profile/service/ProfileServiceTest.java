package com.synapsegraph.profile.service;

import com.synapsegraph.common.exception.EntityNotFoundException;
import com.synapsegraph.identity.domain.AccountStatus;
import com.synapsegraph.identity.domain.Role;
import com.synapsegraph.identity.domain.RoleName;
import com.synapsegraph.identity.domain.User;
import com.synapsegraph.identity.repository.UserRepository;
import com.synapsegraph.profile.domain.Profile;
import com.synapsegraph.profile.dto.ProfileRequest;
import com.synapsegraph.profile.dto.ProfileResponse;
import com.synapsegraph.profile.repository.BandwidthRepository;
import com.synapsegraph.profile.repository.ProfileRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@DisplayName("ProfileService")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ProfileServiceTest {

    @Mock
    private ProfileRepository profileRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private ProfileCompletenessService completenessService;
    @Mock
    private BandwidthRepository bandwidthRepository;

    @InjectMocks
    private ProfileService profileService;

    private User testUser() {
        User user = User.builder().build();
        user.setId(UUID.randomUUID());
        user.setEmail("test@example.com");
        user.setFirstName("Test");
        user.setLastName("User");
        user.setStatus(AccountStatus.ACTIVE);
        Set<Role> roles = new HashSet<>();
        Role role = Role.builder().build();
        role.setId(UUID.randomUUID());
        role.setName(RoleName.DEVELOPER);
        roles.add(role);
        user.setRoles(roles);
        return user;
    }

    private Profile testProfile(User user) {
        Profile profile = Profile.builder().build();
        profile.setId(UUID.randomUUID());
        profile.setUser(user);
        profile.setTitle("Engineer");
        profile.setBio("Test bio");
        profile.setCompletenessPct(java.math.BigDecimal.ZERO);
        profile.setDeveloperSkills(new HashSet<>());
        profile.setDeveloperInterests(new HashSet<>());
        profile.setProjects(new HashSet<>());
        profile.setCareerGoals(new HashSet<>());
        profile.setAvailabilityWindows(new HashSet<>());
        return profile;
    }

    @Nested
    @DisplayName("getProfile()")
    class GetProfile {

        @Test
        @DisplayName("should return profile when user has a profile")
        void shouldReturnProfileWhenExists() {
            // Given
            User user = testUser();
            Profile profile = testProfile(user);
            when(profileRepository.findByUserId(user.getId()))
                .thenReturn(Optional.of(profile));
            when(userRepository.findById(user.getId()))
                .thenReturn(Optional.of(user));
            when(bandwidthRepository.findByProfileId(profile.getId()))
                .thenReturn(Optional.empty());

            // When
            ProfileResponse response = profileService.getProfile(user.getId());

            // Then
            assertThat(response).isNotNull();
            assertThat(response.firstName()).isEqualTo("Test");
            assertThat(response.lastName()).isEqualTo("User");
            assertThat(response.title()).isEqualTo("Engineer");
        }

        @Test
        @DisplayName("should throw EntityNotFoundException when profile not found")
        void shouldThrowWhenProfileNotFound() {
            // Given
            UUID userId = UUID.randomUUID();
            when(profileRepository.findByUserId(userId)).thenReturn(Optional.empty());

            // When & Then
            assertThatThrownBy(() -> profileService.getProfile(userId))
                .isInstanceOf(EntityNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("updateProfile()")
    class UpdateProfile {

        @Test
        @DisplayName("should update profile fields and recalculate completeness")
        void shouldUpdateFieldsAndRecalculate() {
            // Given
            User user = testUser();
            Profile profile = testProfile(user);
            when(profileRepository.findByUserId(user.getId()))
                .thenReturn(Optional.of(profile));
            when(userRepository.findById(user.getId()))
                .thenReturn(Optional.of(user));
            when(bandwidthRepository.findByProfileId(profile.getId()))
                .thenReturn(Optional.empty());
            when(completenessService.calculate(any(), anyBoolean()))
                .thenReturn(75.0);
            when(profileRepository.save(any(Profile.class)))
                .thenReturn(profile);

            ProfileRequest request = new ProfileRequest(
                "Senior Engineer", "Updated bio", "NYC", "UTC",
                null, null, "octocat"
            );

            // When
            ProfileResponse response = profileService.updateProfile(user.getId(), request);

            // Then
            assertThat(response).isNotNull();
            assertThat(response.title()).isEqualTo("Senior Engineer");
            verify(completenessService).calculate(any(Profile.class), anyBoolean());
            verify(profileRepository).save(any(Profile.class));
        }
    }

    @Nested
    @DisplayName("getOrCreateProfile()")
    class GetOrCreateProfile {

        @Test
        @DisplayName("should return existing profile when it exists")
        void shouldReturnExistingProfile() {
            // Given
            UUID userId = UUID.randomUUID();
            Profile profile = testProfile(testUser());
            User user = User.builder().build();
            user.setId(userId);
            profile.setUser(user);
            when(profileRepository.findByUserId(userId))
                .thenReturn(Optional.of(profile));

            // When
            Profile result = profileService.getOrCreateProfile(userId);

            // Then
            assertThat(result).isEqualTo(profile);
            verify(profileRepository, never()).save(any());
        }

        @Test
        @DisplayName("should create new profile when it does not exist")
        void shouldCreateNewProfile() {
            // Given
            UUID userId = UUID.randomUUID();
            User user = User.builder().build();
            user.setId(userId);
            when(userRepository.findById(userId)).thenReturn(Optional.of(user));
            when(profileRepository.findByUserId(userId)).thenReturn(Optional.empty());
            when(profileRepository.save(any(Profile.class)))
                .thenAnswer(inv -> inv.getArgument(0));

            // When
            Profile result = profileService.getOrCreateProfile(userId);

            // Then
            assertThat(result).isNotNull();
            assertThat(result.getUser().getId()).isEqualTo(userId);
            verify(profileRepository).save(any(Profile.class));
        }
    }
}
