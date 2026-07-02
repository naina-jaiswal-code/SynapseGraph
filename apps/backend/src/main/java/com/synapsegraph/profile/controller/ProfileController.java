package com.synapsegraph.profile.controller;

import com.synapsegraph.common.dto.ApiResponse;
import com.synapsegraph.identity.security.UserPrincipal;
import com.synapsegraph.profile.dto.ProfileRequest;
import com.synapsegraph.profile.dto.ProfileResponse;
import com.synapsegraph.profile.service.ProfileService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/profiles")
@Tag(name = "Profiles")
public class ProfileController {

    private final ProfileService profileService;

    public ProfileController(ProfileService profileService) {
        this.profileService = profileService;
    }

    @GetMapping("/me")
    @PreAuthorize("hasAnyRole('DEVELOPER','MANAGER','ADMIN')")
    public ApiResponse<ProfileResponse> getMyProfile(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(profileService.getProfile(principal.getId()));
    }

    @PutMapping("/me")
    @PreAuthorize("hasAnyRole('DEVELOPER','MANAGER','ADMIN')")
    public ApiResponse<ProfileResponse> updateMyProfile(@AuthenticationPrincipal UserPrincipal principal,
                                                        @Valid @RequestBody ProfileRequest request) {
        return ApiResponse.success(profileService.updateProfile(principal.getId(), request));
    }

    @GetMapping("/me/completeness")
    @PreAuthorize("hasAnyRole('DEVELOPER','MANAGER','ADMIN')")
    public ApiResponse<Map<String, Double>> getMyCompleteness(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(Map.of("completenessPct", profileService.getCompleteness(principal.getId())));
    }

    @GetMapping("/{userId}")
    @PreAuthorize("hasAnyRole('MANAGER','ADMIN')")
    public ApiResponse<ProfileResponse> getProfile(@PathVariable UUID userId) {
        return ApiResponse.success(profileService.getProfile(userId));
    }
}
