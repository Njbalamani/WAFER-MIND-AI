package com.wafermind.repo;

import com.wafermind.domain.MaintenanceRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface MaintenanceRecordRepository extends JpaRepository<MaintenanceRecord, UUID> {
    List<MaintenanceRecord> findAllByOrderByCreatedAtDesc();

    List<MaintenanceRecord> findByEquipmentIdOrderByScheduledForDesc(UUID equipmentId);

    long countByEquipmentIdAndStatusIn(UUID equipmentId, Collection<com.wafermind.domain.DomainEnums.MaintenanceStatus> statuses);

    long countBySyntheticTrue();
}
