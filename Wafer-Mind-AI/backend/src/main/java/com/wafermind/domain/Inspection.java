package com.wafermind.domain;

import com.wafermind.domain.DomainEnums.InspectionStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "inspection", indexes = {
        @Index(name = "idx_inspection_wafer", columnList = "wafer_id"),
        @Index(name = "idx_inspection_status", columnList = "status"),
        @Index(name = "idx_inspection_created", columnList = "created_at")
})
public class Inspection extends BaseEntity {
    @Column(name = "inspection_code", nullable = false, unique = true, length = 80)
    private String inspectionCode;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "wafer_id", nullable = false)
    private Wafer wafer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "equipment_id")
    private Equipment equipment;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private InspectionStatus status = InspectionStatus.PENDING_AI;

    @Column(name = "source", nullable = false, length = 40)
    private String source;

    @Column(name = "model_version", length = 80)
    private String modelVersion;

    @Column(name = "ai_confidence")
    private Double aiConfidence;

    @Column(name = "predicted_class", length = 60)
    private String predictedClass;

    @Column(name = "defect_count", nullable = false)
    private int defectCount;

    @Column(name = "summary", columnDefinition = "text")
    private String summary;

    @Column(name = "requires_review", nullable = false)
    private boolean requiresReview;

    @Column(name = "synthetic", nullable = false)
    private boolean synthetic;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private AppUser createdBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by")
    private AppUser reviewedBy;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @Column(name = "review_notes", columnDefinition = "text")
    private String reviewNotes;

    @Version
    @Column(name = "version", nullable = false)
    private long version;
}
