package com.wafermind.domain;

import com.wafermind.domain.DomainEnums.BatchStatus;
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
@Table(name = "production_batch", indexes = {
        @Index(name = "idx_batch_lot", columnList = "wafer_lot_id"),
        @Index(name = "idx_batch_status", columnList = "status")
})
public class ProductionBatch extends BaseEntity {
    @Column(name = "batch_code", nullable = false, unique = true, length = 60)
    private String batchCode;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "wafer_lot_id", nullable = false)
    private WaferLot lot;

    @Column(name = "line", nullable = false, length = 60)
    private String line;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private BatchStatus status = BatchStatus.PLANNED;

    @Column(name = "planned_quantity", nullable = false)
    private int plannedQuantity;

    @Column(name = "completed_quantity", nullable = false)
    private int completedQuantity;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "ended_at")
    private Instant endedAt;

    @Column(name = "synthetic", nullable = false)
    private boolean synthetic;
}
