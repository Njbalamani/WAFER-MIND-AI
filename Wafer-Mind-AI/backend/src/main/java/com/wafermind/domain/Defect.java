package com.wafermind.domain;

import com.wafermind.domain.DomainEnums.DefectSeverity;
import com.wafermind.domain.DomainEnums.DefectStatus;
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
@Table(name = "defect", indexes = {
        @Index(name = "idx_defect_wafer", columnList = "wafer_id"),
        @Index(name = "idx_defect_inspection", columnList = "inspection_id"),
        @Index(name = "idx_defect_type", columnList = "defect_type")
})
public class Defect extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "inspection_id", nullable = false)
    private Inspection inspection;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "wafer_id", nullable = false)
    private Wafer wafer;

    @Column(name = "defect_type", nullable = false, length = 60)
    private String defectType;

    @Column(name = "coordinate_x", nullable = false)
    private double coordinateX;

    @Column(name = "coordinate_y", nullable = false)
    private double coordinateY;

    @Column(name = "size_microns", nullable = false)
    private double sizeMicrons;

    @Enumerated(EnumType.STRING)
    @Column(name = "severity", nullable = false, length = 32)
    private DefectSeverity severity;

    @Column(name = "confidence", nullable = false)
    private double confidence;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private DefectStatus status = DefectStatus.OPEN;

    @Column(name = "source", nullable = false, length = 32)
    private String source = "AI";

    @Column(name = "notes", columnDefinition = "text")
    private String notes;

    @Column(name = "synthetic", nullable = false)
    private boolean synthetic;
}
