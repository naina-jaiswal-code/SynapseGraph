package com.synapsegraph.profile.controller;

import com.synapsegraph.common.dto.ApiResponse;
import com.synapsegraph.identity.security.UserPrincipal;
import com.synapsegraph.profile.dto.DeveloperSkillRequest;
import com.synapsegraph.profile.dto.DeveloperSkillResponse;
import com.synapsegraph.profile.dto.SkillResponse;
import com.synapsegraph.profile.service.SkillService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@Tag(name = "Skills")
public class SkillController {

    private final SkillService skillService;

    public SkillController(SkillService skillService) {
        this.skillService = skillService;
    }

    @GetMapping("/api/v1/profiles/me/skills")
    @PreAuthorize("hasRole('DEVELOPER')")
    public ApiResponse<List<DeveloperSkillResponse>> listProfileSkills(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(skillService.listProfileSkills(principal.getId()));
    }

    @PostMapping("/api/v1/profiles/me/skills")
    @PreAuthorize("hasRole('DEVELOPER')")
    public ResponseEntity<ApiResponse<DeveloperSkillResponse>> addSkillToProfile(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody DeveloperSkillRequest request) {
        DeveloperSkillResponse response = skillService.addSkillToProfile(principal.getId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(response));
    }

    @PutMapping("/api/v1/profiles/me/skills/{id}")
    @PreAuthorize("hasRole('DEVELOPER')")
    public ApiResponse<DeveloperSkillResponse> updateProfileSkill(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID id,
            @Valid @RequestBody DeveloperSkillRequest request) {
        return ApiResponse.success(skillService.updateProfileSkill(principal.getId(), id, request));
    }

    @DeleteMapping("/api/v1/profiles/me/skills/{id}")
    @PreAuthorize("hasRole('DEVELOPER')")
    public ApiResponse<Void> removeSkillFromProfile(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID id) {
        skillService.removeSkillFromProfile(principal.getId(), id);
        return ApiResponse.success(null);
    }

    @GetMapping("/api/v1/skills")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<List<SkillResponse>> listTaxonomy() {
        return ApiResponse.success(skillService.listTaxonomy());
    }

    @GetMapping("/api/v1/skills/categories")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<List<String>> listCategories() {
        return ApiResponse.success(skillService.listCategories());
    }
}
