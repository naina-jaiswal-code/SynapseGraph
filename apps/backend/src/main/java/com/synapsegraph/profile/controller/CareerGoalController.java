package com.synapsegraph.profile.controller;

import com.synapsegraph.common.dto.ApiResponse;
import com.synapsegraph.identity.security.UserPrincipal;
import com.synapsegraph.profile.dto.CareerGoalRequest;
import com.synapsegraph.profile.dto.CareerGoalResponse;
import com.synapsegraph.profile.service.CareerGoalService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/profiles/me/career-goals")
@Tag(name = "Career Goals")
public class CareerGoalController {

    private final CareerGoalService careerGoalService;

    public CareerGoalController(CareerGoalService careerGoalService) {
        this.careerGoalService = careerGoalService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('DEVELOPER','MANAGER','ADMIN')")
    public ApiResponse<CareerGoalResponse> getCareerGoals(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(careerGoalService.getCareerGoals(principal.getId()));
    }

    @PutMapping
    @PreAuthorize("hasAnyRole('DEVELOPER','MANAGER','ADMIN')")
    public ApiResponse<CareerGoalResponse> updateCareerGoals(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CareerGoalRequest request) {
        return ApiResponse.success(careerGoalService.updateCareerGoals(principal.getId(), request));
    }
}
