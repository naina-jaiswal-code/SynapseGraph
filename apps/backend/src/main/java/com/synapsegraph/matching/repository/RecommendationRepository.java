package com.synapsegraph.matching.repository;

import com.synapsegraph.matching.domain.Recommendation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface RecommendationRepository extends JpaRepository<Recommendation, UUID> {

    List<Recommendation> findByTaskIdOrderByRankAsc(UUID taskId);

    Optional<Recommendation> findByTaskIdAndDeveloperId(UUID taskId, UUID developerId);

    void deleteByTaskId(UUID taskId);
}
