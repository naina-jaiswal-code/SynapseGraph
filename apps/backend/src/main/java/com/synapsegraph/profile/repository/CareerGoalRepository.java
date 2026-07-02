package com.synapsegraph.profile.repository;

import com.synapsegraph.profile.domain.CareerGoal;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface CareerGoalRepository extends JpaRepository<CareerGoal, UUID> {

    Optional<CareerGoal> findByProfileId(UUID profileId);
}
