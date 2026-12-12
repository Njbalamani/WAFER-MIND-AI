package com.wafermind.domain;

import com.wafermind.domain.DomainEnums.LotStatus;
import com.wafermind.domain.DomainEnums.WaferStage;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "wafer_lot", indexes = {
        @Index(name = "idx_lot_status", columnList = "status"),
        @Index(name = "idx_lot_product", columnList = "product_code")
})
public class WaferLot extends BaseEntity {
    @Column(name = "lot_code", nullable = false, unique = true, length = 60)
    private String lotCode;

    @Column(name = "product_code", nullable = false, length = 60)
    private String productCode;

    @Column(name = "product_name", nullable = false, length = 160)
    private String productName;

    @Column(name = "quantity", nullable = false)
    private int quantity;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private LotStatus status = LotStatus.CREATED;

    @Enumerated(EnumType.STRING)
    @Column(name = "current_stage", nullable = false, length = 32)
    private WaferStage currentStage = WaferStage.RAW;

    @Column(name = "synthetic", nullable = false)
    private boolean synthetic;

    @Column(name = "notes", columnDefinition = "text")
    private String notes;

    @Version
    @Column(name = "version", nullable = false)
    private long version;
}
