package com.wafermind.repo;

import com.wafermind.domain.EquipmentTelemetry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface EquipmentTelemetryRepository extends JpaRepository<EquipmentTelemetry, UUID> {
    List<EquipmentTelemetry> findByEquipmentIdAndRecordedAtAfterOrderByRecordedAtAsc(UUID equipmentId, Instant after);

    List<EquipmentTelemetry> findTop500ByEquipmentIdOrderByRecordedAtDesc(UUID equipmentId);

    long countBySyntheticTrue();
}
