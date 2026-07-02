package com.synapsegraph.matching.repository;

import com.synapsegraph.matching.domain.RecommendationFeedback;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface RecommendationFeedbackRepository extends JpaRepository<RecommendationFeedback, UUID> {

    List<RecommendationFeedback> findByRecommendationId(UUID recommendationId);
}
