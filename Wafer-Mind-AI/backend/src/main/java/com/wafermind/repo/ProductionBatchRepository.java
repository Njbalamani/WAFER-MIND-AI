package com.wafermind.repo;

import com.wafermind.domain.ProductionBatch;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProductionBatchRepository extends JpaRepository<ProductionBatch, UUID> {
    List<ProductionBatch> findAllByOrderByCreatedAtDesc();

    List<ProductionBatch> findByLotIdOrderByStartedAtDesc(UUID lotId);

    Optional<ProductionBatch> findByBatchCode(String batchCode);

    boolean existsByBatchCode(String batchCode);

    long countBySyntheticTrue();
}
