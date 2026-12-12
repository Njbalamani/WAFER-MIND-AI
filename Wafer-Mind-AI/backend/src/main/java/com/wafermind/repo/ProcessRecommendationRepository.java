package com.wafermind.repo;

import com.wafermind.domain.DomainEnums.RecommendationStatus;
import com.wafermind.domain.ProcessRecommendation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ProcessRecommendationRepository extends JpaRepository<ProcessRecommendation, UUID> {
    List<ProcessRecommendation> findAllByOrderByCreatedAtDesc();

    List<ProcessRecommendation> findByStatusOrderByCreatedAtDesc(RecommendationStatus status);

    List<ProcessRecommendation> findByProcessRunId(UUID processRunId);

    long countBySyntheticTrue();
}
