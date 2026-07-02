package com.synapsegraph.profile.repository;

import com.synapsegraph.profile.domain.AvailabilityWindow;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface AvailabilityWindowRepository extends JpaRepository<AvailabilityWindow, UUID> {

    List<AvailabilityWindow> findByProfileId(UUID profileId);
}
