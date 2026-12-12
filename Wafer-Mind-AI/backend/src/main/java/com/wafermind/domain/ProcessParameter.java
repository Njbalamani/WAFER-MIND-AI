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
@Table(name = "process_parameter", indexes = {
        @Index(name = "idx_param_run", columnList = "process_run_id"),
        @Index(name = "idx_param_name", columnList = "parameter_name")
})
public class ProcessParameter extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "process_run_id", nullable = false)
    private ProcessRun processRun;

    @Column(name = "parameter_name", nullable = false, length = 80)
    private String parameterName;

    @Column(name = "measurement_value", nullable = false)
    private double value;

    @Column(name = "unit", nullable = false, length = 32)
    private String unit;

    @Column(name = "lower_limit")
    private Double lowerLimit;

    @Column(name = "upper_limit")
    private Double upperLimit;

    @Column(name = "within_spec", nullable = false)
    private boolean withinSpec;

    @Column(name = "recorded_at", nullable = false)
    private Instant recordedAt;
}
