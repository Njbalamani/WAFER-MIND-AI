package com.wafermind.repo;

import com.wafermind.domain.DomainEnums.IncidentStatus;
import com.wafermind.domain.QualityIncident;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface QualityIncidentRepository extends JpaRepository<QualityIncident, UUID> {
    List<QualityIncident> findAllByOrderByOpenedAtDesc();

    List<QualityIncident> findByStatusOrderByOpenedAtDesc(IncidentStatus status);

    Optional<QualityIncident> findByIncidentCode(String code);

    List<QualityIncident> findByLotIdOrderByOpenedAtDesc(UUID lotId);

    List<QualityIncident> findByWaferIdOrderByOpenedAtDesc(UUID waferId);

    long countByLotIdAndStatusNotIn(UUID lotId, java.util.Collection<IncidentStatus> statuses);

    long countByStatusNotIn(java.util.Collection<IncidentStatus> statuses);

    long countBySyntheticTrue();
}
