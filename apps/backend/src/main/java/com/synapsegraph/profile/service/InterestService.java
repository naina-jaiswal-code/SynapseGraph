package com.synapsegraph.profile.service;

import com.synapsegraph.common.exception.BusinessException;
import com.synapsegraph.common.exception.EntityNotFoundException;
import com.synapsegraph.common.exception.ErrorCode;
import com.synapsegraph.profile.domain.DeveloperInterest;
import com.synapsegraph.profile.domain.Interest;
import com.synapsegraph.profile.domain.Profile;
import com.synapsegraph.profile.repository.DeveloperInterestRepository;
import com.synapsegraph.profile.repository.InterestRepository;
import com.synapsegraph.profile.repository.ProfileRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class InterestService {

    private static final Logger log = LoggerFactory.getLogger(InterestService.class);

    private final InterestRepository interestRepository;
    private final DeveloperInterestRepository developerInterestRepository;
    private final ProfileRepository profileRepository;

    public InterestService(InterestRepository interestRepository,
                           DeveloperInterestRepository developerInterestRepository,
                           ProfileRepository profileRepository) {
        this.interestRepository = interestRepository;
        this.developerInterestRepository = developerInterestRepository;
        this.profileRepository = profileRepository;
    }

    public List<String> listTaxonomy() {
        return interestRepository.findByIsCustomFalse().stream()
                .map(Interest::getName)
                .toList();
    }

    public void addInterestToProfile(UUID userId, UUID interestId) {
        Profile profile = getProfileOrThrow(userId);
        Interest interest = interestRepository.findById(interestId)
                .orElseThrow(() -> new EntityNotFoundException("Interest", interestId));

        boolean exists = profile.getDeveloperInterests() != null
                && profile.getDeveloperInterests().stream()
                .anyMatch(di -> di.getInterest().getId().equals(interestId));
        if (exists) {
            throw new BusinessException(ErrorCode.DUPLICATE_ENTITY, "Interest already added to profile");
        }

        DeveloperInterest developerInterest = DeveloperInterest.builder()
                .profile(profile)
                .interest(interest)
                .build();

        developerInterestRepository.save(developerInterest);
        log.info("Interest {} added to profile for user {}", interest.getName(), userId);
    }

    public void removeInterestFromProfile(UUID userId, UUID interestId) {
        Profile profile = getProfileOrThrow(userId);
        developerInterestRepository.deleteByProfileIdAndInterestId(profile.getId(), interestId);
        log.info("Interest {} removed from profile for user {}", interestId, userId);
    }

    public List<String> listProfileInterests(UUID userId) {
        Profile profile = getProfileOrThrow(userId);
        return profile.getDeveloperInterests() == null
                ? List.of()
                : profile.getDeveloperInterests().stream()
                        .map(di -> di.getInterest().getName())
                        .toList();
    }

    private Profile getProfileOrThrow(UUID userId) {
        return profileRepository.findByUserId(userId)
                .orElseThrow(() -> new EntityNotFoundException("Profile", userId));
    }
}
