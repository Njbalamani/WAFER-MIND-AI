package com.wafermind.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "equipment_telemetry", indexes = {
        @Index(name = "idx_telemetry_equipment_time", columnList = "equipment_id,recorded_at"),
        @Index(name = "idx_telemetry_sensor", columnList = "sensor_name")
})
public class EquipmentTelemetry extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "equipment_id", nullable = false)
    private Equipment equipment;

    @Column(name = "external_id", length = 100)
    private String externalId;

    @Column(name = "recorded_at", nullable = false)
    private Instant recordedAt;

    @Column(name = "sensor_name", nullable = false, length = 80)
    private String sensorName;

    @Column(name = "metric_value", nullable = false)
    private double value;

    @Column(name = "unit", nullable = false, length = 32)
    private String unit;

    @Column(name = "sensor_status", nullable = false, length = 32)
    private String status = "NOMINAL";

    @Column(name = "synthetic", nullable = false)
    private boolean synthetic;
}
