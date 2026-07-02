package com.synapsegraph.matching.repository;

import com.synapsegraph.matching.domain.RecommendationDimensionScore;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface RecommendationDimensionScoreRepository extends JpaRepository<RecommendationDimensionScore, UUID> {

    List<RecommendationDimensionScore> findByRecommendationId(UUID recommendationId);

    void deleteByRecommendationId(UUID recommendationId);
}
