package com.synapsegraph.profile.controller;

import com.synapsegraph.common.dto.ApiResponse;
import com.synapsegraph.identity.security.UserPrincipal;
import com.synapsegraph.profile.dto.AvailabilityWindowRequest;
import com.synapsegraph.profile.dto.AvailabilityWindowResponse;
import com.synapsegraph.profile.dto.BandwidthRequest;
import com.synapsegraph.profile.dto.BandwidthResponse;
import com.synapsegraph.profile.service.BandwidthService;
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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/profiles/me")
@Tag(name = "Bandwidth & Availability")
public class BandwidthController {

    private final BandwidthService bandwidthService;

    public BandwidthController(BandwidthService bandwidthService) {
        this.bandwidthService = bandwidthService;
    }

    @GetMapping("/bandwidth")
    @PreAuthorize("hasAnyRole('DEVELOPER','MANAGER','ADMIN')")
    public ApiResponse<BandwidthResponse> getBandwidth(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(bandwidthService.getBandwidth(principal.getId()));
    }

    @PutMapping("/bandwidth")
    @PreAuthorize("hasAnyRole('DEVELOPER','MANAGER','ADMIN')")
    public ApiResponse<BandwidthResponse> setBandwidth(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody BandwidthRequest request) {
        return ApiResponse.success(bandwidthService.setBandwidth(principal.getId(), request));
    }

    @GetMapping("/availability")
    @PreAuthorize("hasAnyRole('DEVELOPER','MANAGER','ADMIN')")
    public ApiResponse<List<AvailabilityWindowResponse>> listAvailabilityWindows(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(bandwidthService.listAvailabilityWindows(principal.getId()));
    }

    @PostMapping("/availability")
    @PreAuthorize("hasAnyRole('DEVELOPER','MANAGER','ADMIN')")
    public ResponseEntity<ApiResponse<AvailabilityWindowResponse>> addAvailabilityWindow(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody AvailabilityWindowRequest request) {
        AvailabilityWindowResponse response =
                bandwidthService.addAvailabilityWindow(principal.getId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(response));
    }

    @DeleteMapping("/availability/{id}")
    @PreAuthorize("hasAnyRole('DEVELOPER','MANAGER','ADMIN')")
    public ApiResponse<Void> removeAvailabilityWindow(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID id) {
        bandwidthService.removeAvailabilityWindow(principal.getId(), id);
        return ApiResponse.success(null);
    }
}
