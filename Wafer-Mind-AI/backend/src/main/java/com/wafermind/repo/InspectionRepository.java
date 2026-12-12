package com.wafermind.repo;

import com.wafermind.domain.DomainEnums.InspectionStatus;
import com.wafermind.domain.Inspection;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InspectionRepository extends JpaRepository<Inspection, UUID> {
    Page<Inspection> findAllByOrderByCreatedAtDesc(Pageable pageable);

    List<Inspection> findByWaferIdOrderByCreatedAtDesc(UUID waferId);

    List<Inspection> findByWafer_Lot_Id(UUID lotId);

    Page<Inspection> findByStatusOrderByCreatedAtDesc(InspectionStatus status, Pageable pageable);

    Optional<Inspection> findByInspectionCode(String code);

    long countByRequiresReviewTrue();

    long countByStatusIn(java.util.Collection<InspectionStatus> statuses);

    long countByCreatedAtAfter(java.time.Instant after);

    long countBySyntheticTrue();
}
