package com.synapsegraph.profile.service;

import com.synapsegraph.common.exception.EntityNotFoundException;
import com.synapsegraph.profile.domain.CareerGoal;
import com.synapsegraph.profile.domain.Profile;
import com.synapsegraph.profile.dto.CareerGoalRequest;
import com.synapsegraph.profile.dto.CareerGoalResponse;
import com.synapsegraph.profile.repository.CareerGoalRepository;
import com.synapsegraph.profile.repository.ProfileRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class CareerGoalService {

    private static final Logger log = LoggerFactory.getLogger(CareerGoalService.class);

    private final CareerGoalRepository careerGoalRepository;
    private final ProfileRepository profileRepository;

    public CareerGoalService(CareerGoalRepository careerGoalRepository,
                             ProfileRepository profileRepository) {
        this.careerGoalRepository = careerGoalRepository;
        this.profileRepository = profileRepository;
    }

    public CareerGoalResponse getCareerGoals(UUID userId) {
        Profile profile = getProfileOrThrow(userId);
        return careerGoalRepository.findByProfileId(profile.getId())
                .map(this::toCareerGoalResponse)
                .orElse(null);
    }

    public CareerGoalResponse updateCareerGoals(UUID userId, CareerGoalRequest request) {
        Profile profile = getProfileOrThrow(userId);

        CareerGoal careerGoal = careerGoalRepository.findByProfileId(profile.getId())
                .orElseGet(() -> CareerGoal.builder().profile(profile).build());

        careerGoal.setTargetRole(request.targetRole());
        careerGoal.setDesiredSkills(request.desiredSkills());
        careerGoal.setGrowthAreas(request.growthAreas());
        careerGoal.setNotes(request.notes());

        careerGoal = careerGoalRepository.save(careerGoal);
        log.info("Career goals updated for user {}", userId);

        return toCareerGoalResponse(careerGoal);
    }

    private Profile getProfileOrThrow(UUID userId) {
        return profileRepository.findByUserId(userId)
                .orElseThrow(() -> new EntityNotFoundException("Profile", userId));
    }

    private CareerGoalResponse toCareerGoalResponse(CareerGoal cg) {
        return new CareerGoalResponse(
                cg.getId(),
                cg.getTargetRole(),
                cg.getDesiredSkills() != null ? cg.getDesiredSkills() : List.of(),
                cg.getGrowthAreas() != null ? cg.getGrowthAreas() : List.of(),
                cg.getNotes()
        );
    }
}
