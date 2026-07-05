package com.synapsegraph.integration.controller;

import com.synapsegraph.common.dto.ApiResponse;
import com.synapsegraph.identity.security.UserPrincipal;
import com.synapsegraph.integration.dto.GithubConnectRequest;
import com.synapsegraph.integration.dto.GithubSyncResponse;
import com.synapsegraph.integration.dto.IntegrationResponse;
import com.synapsegraph.integration.dto.JiraConnectRequest;
import com.synapsegraph.integration.dto.JiraSyncResponse;
import com.synapsegraph.integration.dto.SlackConnectRequest;
import com.synapsegraph.integration.service.GithubIntegrationService;
import com.synapsegraph.integration.service.GithubIntegrationService.GithubRepoSummary;
import com.synapsegraph.integration.service.JiraIntegrationService;
import com.synapsegraph.integration.service.SlackIntegrationService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/integrations")
@Tag(name = "Integrations")
public class IntegrationController {

    private final GithubIntegrationService githubService;
    private final JiraIntegrationService jiraService;
    private final SlackIntegrationService slackService;

    public IntegrationController(GithubIntegrationService githubService,
                                 JiraIntegrationService jiraService,
                                 SlackIntegrationService slackService) {
        this.githubService = githubService;
        this.jiraService = jiraService;
        this.slackService = slackService;
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<List<IntegrationResponse>> listIntegrations(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(githubService.getIntegrations(principal.getId()));
    }

    @PostMapping("/github/connect")
    @PreAuthorize("hasAnyRole('DEVELOPER','MANAGER','ADMIN')")
    public ApiResponse<IntegrationResponse> connectGithub(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody GithubConnectRequest request) {
        return ApiResponse.success(githubService.connect(principal.getId(), request));
    }

    @DeleteMapping("/github")
    @PreAuthorize("hasRole('DEVELOPER')")
    public ApiResponse<Void> disconnectGithub(@AuthenticationPrincipal UserPrincipal principal) {
        githubService.disconnect(principal.getId());
        return ApiResponse.success(null);
    }

    @PostMapping("/github/sync")
    @PreAuthorize("hasRole('DEVELOPER')")
    public ApiResponse<GithubSyncResponse> syncGithub(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(githubService.sync(principal.getId()));
    }

    @GetMapping("/github/repos")
    @PreAuthorize("hasRole('DEVELOPER')")
    public ApiResponse<List<GithubRepoSummary>> getGithubRepos(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(githubService.getUserRepos(principal.getId()));
    }

    @PostMapping("/github/issues")
    @PreAuthorize("hasAnyRole('MANAGER','ADMIN')")
    public ApiResponse<String> createGithubIssue(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody CreateGithubIssueRequest request) {
        String issueRef = githubService.createIssue(
                principal.getId(),
                request.repoFullName(),
                request.title(),
                request.description()
        );
        return ApiResponse.success(issueRef);
    }

    @PostMapping("/jira/connect")
    @PreAuthorize("hasAnyRole('MANAGER','ADMIN')")
    public ApiResponse<IntegrationResponse> connectJira(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody JiraConnectRequest request) {
        return ApiResponse.success(jiraService.connect(principal.getId(), request));
    }

    @DeleteMapping("/jira")
    @PreAuthorize("hasAnyRole('MANAGER','ADMIN')")
    public ApiResponse<Void> disconnectJira(@AuthenticationPrincipal UserPrincipal principal) {
        jiraService.disconnect(principal.getId());
        return ApiResponse.success(null);
    }

    @PostMapping("/jira/sync")
    @PreAuthorize("hasAnyRole('MANAGER','ADMIN')")
    public ApiResponse<JiraSyncResponse> syncJira(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(jiraService.sync(principal.getId()));
    }

    @PostMapping("/slack/connect")
    @PreAuthorize("hasAnyRole('MANAGER','ADMIN','DEVELOPER')")
    public ApiResponse<IntegrationResponse> connectSlack(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody SlackConnectRequest request) {
        return ApiResponse.success(slackService.connect(principal.getId(), request));
    }

    @DeleteMapping("/slack")
    @PreAuthorize("hasAnyRole('MANAGER','ADMIN','DEVELOPER')")
    public ApiResponse<Void> disconnectSlack(@AuthenticationPrincipal UserPrincipal principal) {
        slackService.disconnect(principal.getId());
        return ApiResponse.success(null);
    }

    public record CreateGithubIssueRequest(
            String repoFullName,
            String title,
            String description
    ) {
    }
}
