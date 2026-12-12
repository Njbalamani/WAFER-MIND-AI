package com.wafermind.domain;

import com.wafermind.domain.DomainEnums.ProcessRunStatus;
import com.wafermind.domain.DomainEnums.WaferStage;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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
@Table(name = "process_run", indexes = {
        @Index(name = "idx_run_lot", columnList = "wafer_lot_id"),
        @Index(name = "idx_run_equipment", columnList = "equipment_id"),
        @Index(name = "idx_run_process", columnList = "manufacturing_process_id"),
        @Index(name = "idx_run_started", columnList = "started_at")
})
public class ProcessRun extends BaseEntity {
    @Column(name = "run_code", nullable = false, unique = true, length = 80)
    private String runCode;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "manufacturing_process_id", nullable = false)
    private ManufacturingProcess process;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "wafer_lot_id", nullable = false)
    private WaferLot lot;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "production_batch_id")
    private ProductionBatch batch;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "wafer_id")
    private Wafer wafer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "equipment_id")
    private Equipment equipment;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private ProcessRunStatus status = ProcessRunStatus.SCHEDULED;

    @Enumerated(EnumType.STRING)
    @Column(name = "stage", nullable = false, length = 32)
    private WaferStage stage;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "operator_id")
    private AppUser operator;

    @Column(name = "notes", columnDefinition = "text")
    private String notes;

    @Column(name = "synthetic", nullable = false)
    private boolean synthetic;
}
