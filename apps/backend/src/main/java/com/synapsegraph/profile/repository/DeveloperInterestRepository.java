package com.synapsegraph.profile.repository;

import com.synapsegraph.profile.domain.DeveloperInterest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface DeveloperInterestRepository extends JpaRepository<DeveloperInterest, UUID> {

    List<DeveloperInterest> findByProfileId(UUID profileId);

    void deleteByProfileIdAndInterestId(UUID profileId, UUID interestId);
}
