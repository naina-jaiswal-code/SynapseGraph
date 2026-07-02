package com.synapsegraph.analytics.controller;

import com.synapsegraph.analytics.dto.AssignmentHistoryItem;
import com.synapsegraph.analytics.dto.DeveloperSelfAnalytics;
import com.synapsegraph.analytics.dto.OrgAnalyticsResponse;
import com.synapsegraph.analytics.dto.RecommendationEffectivenessResponse;
import com.synapsegraph.analytics.dto.SkillDistributionItem;
import com.synapsegraph.analytics.dto.SkillGapItem;
import com.synapsegraph.analytics.dto.TeamAnalyticsResponse;
import com.synapsegraph.analytics.dto.TeamMemberSummary;
import com.synapsegraph.analytics.dto.WorkloadItem;
import com.synapsegraph.analytics.service.OrgAnalyticsService;
import com.synapsegraph.analytics.service.TeamAnalyticsService;
import com.synapsegraph.common.dto.ApiResponse;
import com.synapsegraph.common.dto.PageResponse;
import com.synapsegraph.identity.security.UserPrincipal;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/analytics")
@Tag(name = "Analytics")
public class AnalyticsController {

    private final TeamAnalyticsService teamAnalyticsService;
    private final OrgAnalyticsService orgAnalyticsService;

    public AnalyticsController(TeamAnalyticsService teamAnalyticsService,
                               OrgAnalyticsService orgAnalyticsService) {
        this.teamAnalyticsService = teamAnalyticsService;
        this.orgAnalyticsService = orgAnalyticsService;
    }

    @GetMapping("/team")
    @PreAuthorize("hasAnyRole('MANAGER','ADMIN')")
    public ApiResponse<TeamAnalyticsResponse> getTeamAnalytics(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(teamAnalyticsService.getTeamAnalytics(principal.getId()));
    }

    @GetMapping("/team/members")
    @PreAuthorize("hasAnyRole('MANAGER','ADMIN')")
    public ApiResponse<PageResponse<TeamMemberSummary>> getTeamMembers(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String skill,
            @RequestParam(required = false) String availability,
            Pageable pageable) {
        return ApiResponse.success(teamAnalyticsService.getTeamMembers(
                principal.getId(), search, skill, availability, pageable));
    }

    @GetMapping("/team/skill-distribution")
    @PreAuthorize("hasAnyRole('MANAGER','ADMIN')")
    public ApiResponse<List<SkillDistributionItem>> getSkillDistribution(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(teamAnalyticsService.getSkillDistribution(principal.getId()));
    }

    @GetMapping("/team/workload")
    @PreAuthorize("hasAnyRole('MANAGER','ADMIN')")
    public ApiResponse<List<WorkloadItem>> getWorkloadDistribution(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(teamAnalyticsService.getWorkloadDistribution(principal.getId()));
    }

    @GetMapping("/team/assignments")
    @PreAuthorize("hasAnyRole('MANAGER','ADMIN')")
    public ApiResponse<List<AssignmentHistoryItem>> getAssignmentHistory(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(teamAnalyticsService.getAssignmentHistory(principal.getId()));
    }

    @GetMapping("/team/recommendation-effectiveness")
    @PreAuthorize("hasAnyRole('MANAGER','ADMIN')")
    public ApiResponse<RecommendationEffectivenessResponse> getRecommendationEffectiveness(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(
                teamAnalyticsService.getRecommendationEffectiveness(principal.getId()));
    }

    @GetMapping("/org")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<OrgAnalyticsResponse> getOrgAnalytics() {
        return ApiResponse.success(orgAnalyticsService.getOrgAnalytics());
    }

    @GetMapping("/org/skill-gaps")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<List<SkillGapItem>> getSkillGaps() {
        return ApiResponse.success(orgAnalyticsService.getSkillGaps());
    }

    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<DeveloperSelfAnalytics> getDeveloperSelfAnalytics(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(
                orgAnalyticsService.getDeveloperSelfAnalytics(principal.getId()));
    }
}
