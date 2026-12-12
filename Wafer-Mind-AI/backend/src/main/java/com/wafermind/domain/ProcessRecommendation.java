package com.wafermind.domain;

import com.wafermind.domain.DomainEnums.RecommendationStatus;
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
@Table(name = "process_recommendation", indexes = {
        @Index(name = "idx_recommendation_status", columnList = "status"),
        @Index(name = "idx_recommendation_run", columnList = "process_run_id")
})
public class ProcessRecommendation extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "process_run_id", nullable = false)
    private ProcessRun processRun;

    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @Column(name = "rationale", nullable = false, columnDefinition = "text")
    private String rationale;

    @Column(name = "evidence_json", columnDefinition = "text")
    private String evidenceJson;

    @Column(name = "constraints_json", columnDefinition = "text")
    private String constraintsJson;

    @Column(name = "expected_impact_json", columnDefinition = "text")
    private String expectedImpactJson;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private RecommendationStatus status = RecommendationStatus.DRAFT;

    @Column(name = "model_version", nullable = false, length = 80)
    private String modelVersion;

    @Column(name = "requires_human_approval", nullable = false)
    private boolean requiresHumanApproval = true;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private AppUser createdBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by")
    private AppUser reviewedBy;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @Column(name = "decision_notes", columnDefinition = "text")
    private String decisionNotes;

    @Column(name = "synthetic", nullable = false)
    private boolean synthetic;

    @Version
    @Column(name = "version", nullable = false)
    private long version;
}
