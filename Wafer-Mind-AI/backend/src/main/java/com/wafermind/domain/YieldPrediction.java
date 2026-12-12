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

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "yield_prediction", indexes = {
        @Index(name = "idx_yield_lot", columnList = "wafer_lot_id"),
        @Index(name = "idx_yield_created", columnList = "created_at")
})
public class YieldPrediction extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "wafer_lot_id", nullable = false)
    private WaferLot lot;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "production_batch_id")
    private ProductionBatch batch;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "wafer_id")
    private Wafer wafer;

    @Column(name = "predicted_yield_percent", nullable = false)
    private double predictedYield;

    @Column(name = "lower_bound_percent", nullable = false)
    private double lowerBound;

    @Column(name = "upper_bound_percent", nullable = false)
    private double upperBound;

    @Column(name = "confidence", nullable = false)
    private double confidence;

    @Column(name = "model_version", nullable = false, length = 80)
    private String modelVersion;

    @Column(name = "advisory_only", nullable = false)
    private boolean advisoryOnly;

    @Column(name = "factors_json", columnDefinition = "text")
    private String factorsJson;

    @Column(name = "summary", columnDefinition = "text")
    private String summary;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private AppUser createdBy;

    @Column(name = "synthetic", nullable = false)
    private boolean synthetic;
}
