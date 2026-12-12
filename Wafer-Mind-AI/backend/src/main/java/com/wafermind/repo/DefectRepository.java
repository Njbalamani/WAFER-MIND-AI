package com.wafermind.repo;

import com.wafermind.domain.Defect;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface DefectRepository extends JpaRepository<Defect, UUID> {
    List<Defect> findByInspectionId(UUID inspectionId);

    List<Defect> findByWaferId(UUID waferId);

    List<Defect> findByWafer_Lot_Id(UUID lotId);

    List<Defect> findByCreatedAtAfter(java.time.Instant after);

    long countByWaferIdAndStatusIn(UUID waferId, java.util.Collection<com.wafermind.domain.DomainEnums.DefectStatus> statuses);

    long countBySyntheticTrue();
}
