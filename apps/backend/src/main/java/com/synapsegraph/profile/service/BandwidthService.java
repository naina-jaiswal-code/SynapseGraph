package com.synapsegraph.profile.service;

import com.synapsegraph.common.exception.BusinessException;
import com.synapsegraph.common.exception.EntityNotFoundException;
import com.synapsegraph.common.exception.ErrorCode;
import com.synapsegraph.profile.domain.AvailabilityWindow;
import com.synapsegraph.profile.domain.Bandwidth;
import com.synapsegraph.profile.domain.Profile;
import com.synapsegraph.profile.dto.AvailabilityWindowRequest;
import com.synapsegraph.profile.dto.AvailabilityWindowResponse;
import com.synapsegraph.profile.dto.BandwidthRequest;
import com.synapsegraph.profile.dto.BandwidthResponse;
import com.synapsegraph.profile.repository.AvailabilityWindowRepository;
import com.synapsegraph.profile.repository.BandwidthRepository;
import com.synapsegraph.profile.repository.ProfileRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
@Transactional
public class BandwidthService {

    private static final Logger log = LoggerFactory.getLogger(BandwidthService.class);

    private final BandwidthRepository bandwidthRepository;
    private final ProfileRepository profileRepository;
    private final AvailabilityWindowRepository availabilityWindowRepository;

    public BandwidthService(BandwidthRepository bandwidthRepository,
                            ProfileRepository profileRepository,
                            AvailabilityWindowRepository availabilityWindowRepository) {
        this.bandwidthRepository = bandwidthRepository;
        this.profileRepository = profileRepository;
        this.availabilityWindowRepository = availabilityWindowRepository;
    }

    public BandwidthResponse getBandwidth(UUID userId) {
        Profile profile = getProfileOrThrow(userId);
        return bandwidthRepository.findByProfileId(profile.getId())
                .map(this::toBandwidthResponse)
                .orElse(null);
    }

    public BandwidthResponse setBandwidth(UUID userId, BandwidthRequest request) {
        Profile profile = getProfileOrThrow(userId);

        Bandwidth bandwidth = bandwidthRepository.findByProfileId(profile.getId())
                .orElseGet(() -> Bandwidth.builder().profile(profile).build());

        bandwidth.setCurrentPct(request.currentPct());
        bandwidth.setAutoCalculated(request.autoCalculated());
        bandwidth.setManuallyOverridden(true);
        bandwidth.setLastCalculatedAt(Instant.now());

        bandwidth = bandwidthRepository.save(bandwidth);
        log.info("Bandwidth set to {} for user {}", request.currentPct(), userId);

        return toBandwidthResponse(bandwidth);
    }

    public List<AvailabilityWindowResponse> listAvailabilityWindows(UUID userId) {
        Profile profile = getProfileOrThrow(userId);
        return Optional.ofNullable(profile.getAvailabilityWindows())
                .orElse(Set.of())
                .stream()
                .map(this::toAvailabilityWindowResponse)
                .toList();
    }

    public AvailabilityWindowResponse addAvailabilityWindow(UUID userId, AvailabilityWindowRequest request) {
        Profile profile = getProfileOrThrow(userId);

        AvailabilityWindow window = AvailabilityWindow.builder()
                .profile(profile)
                .startDate(request.startDate())
                .endDate(request.endDate())
                .reason(request.reason())
                .build();

        window = availabilityWindowRepository.save(window);
        log.info("Availability window added for user {}", userId);

        return toAvailabilityWindowResponse(window);
    }

    public void removeAvailabilityWindow(UUID userId, UUID windowId) {
        AvailabilityWindow window = availabilityWindowRepository.findById(windowId)
                .orElseThrow(() -> new EntityNotFoundException("AvailabilityWindow", windowId));

        if (!window.getProfile().getUser().getId().equals(userId)) {
            throw new BusinessException(
                    ErrorCode.ACCESS_DENIED,
                    "Availability window does not belong to user");
        }

        availabilityWindowRepository.delete(window);
        log.info("Availability window {} removed for user {}", windowId, userId);
    }

    private Profile getProfileOrThrow(UUID userId) {
        return profileRepository.findByUserId(userId)
                .orElseThrow(() -> new EntityNotFoundException("Profile", userId));
    }

    private BandwidthResponse toBandwidthResponse(Bandwidth bw) {
        return new BandwidthResponse(
                bw.getId(),
                bw.getCurrentPct() != null ? bw.getCurrentPct().doubleValue() : 0.0,
                bw.isAutoCalculated(),
                bw.isManuallyOverridden(),
                bw.getLastCalculatedAt()
        );
    }

    private AvailabilityWindowResponse toAvailabilityWindowResponse(AvailabilityWindow aw) {
        return new AvailabilityWindowResponse(
                aw.getId(),
                aw.getStartDate(),
                aw.getEndDate(),
                aw.getReason()
        );
    }
}
