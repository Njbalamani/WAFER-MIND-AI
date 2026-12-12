package com.wafermind.repo;

import com.wafermind.domain.YieldPrediction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface YieldPredictionRepository extends JpaRepository<YieldPrediction, UUID> {
    List<YieldPrediction> findAllByOrderByCreatedAtDesc();

    List<YieldPrediction> findByLotIdOrderByCreatedAtDesc(UUID lotId);

    Optional<YieldPrediction> findTopByLotIdOrderByCreatedAtDesc(UUID lotId);

    long countBySyntheticTrue();
}
