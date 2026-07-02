package com.synapsegraph.profile.repository;

import com.synapsegraph.profile.domain.Bandwidth;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface BandwidthRepository extends JpaRepository<Bandwidth, UUID> {

    Optional<Bandwidth> findByProfileId(UUID profileId);
}
