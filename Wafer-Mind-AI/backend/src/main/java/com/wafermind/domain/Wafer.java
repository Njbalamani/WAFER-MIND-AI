package com.wafermind.domain;

import com.wafermind.domain.DomainEnums.WaferStage;
import com.wafermind.domain.DomainEnums.WaferStatus;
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

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "wafer", indexes = {
        @Index(name = "idx_wafer_lot", columnList = "wafer_lot_id"),
        @Index(name = "idx_wafer_status", columnList = "status")
})
public class Wafer extends BaseEntity {
    @Column(name = "wafer_code", nullable = false, unique = true, length = 80)
    private String waferCode;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "wafer_lot_id", nullable = false)
    private WaferLot lot;

    @Column(name = "slot_number", nullable = false)
    private int slotNumber;

    @Column(name = "diameter_mm", nullable = false)
    private int diameterMm;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private WaferStatus status = WaferStatus.AVAILABLE;

    @Enumerated(EnumType.STRING)
    @Column(name = "current_stage", nullable = false, length = 32)
    private WaferStage currentStage = WaferStage.RAW;

    @Column(name = "die_grid_size", nullable = false)
    private int dieGridSize = 25;

    @Column(name = "synthetic", nullable = false)
    private boolean synthetic;

    @Column(name = "notes", columnDefinition = "text")
    private String notes;
}
