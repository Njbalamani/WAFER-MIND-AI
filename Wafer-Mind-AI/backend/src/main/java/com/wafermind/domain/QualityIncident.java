package com.wafermind.domain;

import com.wafermind.domain.DomainEnums.DefectSeverity;
import com.wafermind.domain.DomainEnums.IncidentStatus;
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
@Table(name = "quality_incident", indexes = {
        @Index(name = "idx_incident_status", columnList = "status"),
        @Index(name = "idx_incident_lot", columnList = "wafer_lot_id"),
        @Index(name = "idx_incident_opened", columnList = "opened_at")
})
public class QualityIncident extends BaseEntity {
    @Column(name = "incident_code", nullable = false, unique = true, length = 60)
    private String incidentCode;

    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @Column(name = "description", nullable = false, columnDefinition = "text")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "severity", nullable = false, length = 32)
    private DefectSeverity severity;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private IncidentStatus status = IncidentStatus.OPEN;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "wafer_lot_id")
    private WaferLot lot;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "wafer_id")
    private Wafer wafer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_to")
    private AppUser assignedTo;

    @Column(name = "containment", columnDefinition = "text")
    private String containment;

    @Column(name = "resolution", columnDefinition = "text")
    private String resolution;

    @Column(name = "opened_at", nullable = false)
    private Instant openedAt;

    @Column(name = "closed_at")
    private Instant closedAt;

    @Column(name = "synthetic", nullable = false)
    private boolean synthetic;

    @Version
    @Column(name = "version", nullable = false)
    private long version;
}
