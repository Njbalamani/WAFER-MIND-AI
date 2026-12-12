package com.wafermind.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "manufacturing_process")
public class ManufacturingProcess extends BaseEntity {
    @Column(name = "code", nullable = false, unique = true, length = 60)
    private String code;

    @Column(name = "name", nullable = false, length = 160)
    private String name;

    @Column(name = "process_type", nullable = false, length = 60)
    private String processType;

    @Column(name = "description", columnDefinition = "text")
    private String description;

    @Column(name = "target_parameters_json", columnDefinition = "text")
    private String targetParametersJson;

    @Column(name = "synthetic", nullable = false)
    private boolean synthetic;
}
