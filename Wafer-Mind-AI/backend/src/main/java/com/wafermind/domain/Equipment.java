package com.wafermind.domain;

import com.wafermind.domain.DomainEnums.EquipmentStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "equipment", indexes = {
        @Index(name = "idx_equipment_status", columnList = "status")
})
public class Equipment extends BaseEntity {
    @Column(name = "equipment_code", nullable = false, unique = true, length = 60)
    private String equipmentCode;

    @Column(name = "name", nullable = false, length = 120)
    private String name;

    @Column(name = "equipment_type", nullable = false, length = 60)
    private String equipmentType;

    @Column(name = "location", nullable = false, length = 120)
    private String location;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private EquipmentStatus status = EquipmentStatus.UP;

    @Column(name = "utilization_percent", nullable = false)
    private double utilizationPercent;

    @Column(name = "health_score", nullable = false)
    private double healthScore = 100.0;

    @Column(name = "risk_score", nullable = false)
    private double riskScore;

    @Column(name = "risk_assessed_at")
    private Instant riskAssessedAt;

    @Column(name = "synthetic", nullable = false)
    private boolean synthetic;
}
