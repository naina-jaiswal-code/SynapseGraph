package com.synapsegraph.profile.controller;

import com.synapsegraph.common.dto.ApiResponse;
import com.synapsegraph.identity.security.UserPrincipal;
import com.synapsegraph.profile.dto.InterestRequest;
import com.synapsegraph.profile.service.InterestService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@Tag(name = "Interests")
public class InterestController {

    private final InterestService interestService;

    public InterestController(InterestService interestService) {
        this.interestService = interestService;
    }

    @GetMapping("/api/v1/profiles/me/interests")
    @PreAuthorize("hasAnyRole('DEVELOPER','MANAGER','ADMIN')")
    public ApiResponse<List<String>> listProfileInterests(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(interestService.listProfileInterests(principal.getId()));
    }

    @PostMapping("/api/v1/profiles/me/interests")
    @PreAuthorize("hasAnyRole('DEVELOPER','MANAGER','ADMIN')")
    public ApiResponse<Void> addInterestToProfile(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody InterestRequest request) {
        interestService.addInterestToProfile(principal.getId(), request.interestId());
        return ApiResponse.success(null);
    }

    @DeleteMapping("/api/v1/profiles/me/interests/{interestId}")
    @PreAuthorize("hasAnyRole('DEVELOPER','MANAGER','ADMIN')")
    public ApiResponse<Void> removeInterestFromProfile(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID interestId) {
        interestService.removeInterestFromProfile(principal.getId(), interestId);
        return ApiResponse.success(null);
    }

    @GetMapping("/api/v1/interests")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<List<String>> listTaxonomy() {
        return ApiResponse.success(interestService.listTaxonomy());
    }
}
