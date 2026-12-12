package com.wafermind.web;

import com.wafermind.ai.AiClient;
import com.wafermind.ai.AiUnavailableException;
import com.wafermind.config.WaferMindProperties;
import com.wafermind.repo.DefectRepository;
import com.wafermind.repo.EquipmentRepository;
import com.wafermind.repo.EquipmentTelemetryRepository;
import com.wafermind.repo.InspectionRepository;
import com.wafermind.repo.ProductionBatchRepository;
import com.wafermind.repo.QualityIncidentRepository;
import com.wafermind.repo.WaferLotRepository;
import com.wafermind.repo.WaferRepository;
import com.wafermind.web.Dtos.MetaResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class SystemController {
    private final WaferMindProperties properties;
    private final WaferLotRepository lotRepository;
    private final WaferRepository waferRepository;
    private final ProductionBatchRepository batchRepository;
    private final EquipmentRepository equipmentRepository;
    private final EquipmentTelemetryRepository telemetryRepository;
    private final InspectionRepository inspectionRepository;
    private final DefectRepository defectRepository;
    private final QualityIncidentRepository incidentRepository;
    private final AiClient aiClient;
    private final com.wafermind.service.AiMetadataCache aiMetadataCache;

    public SystemController(WaferMindProperties properties, WaferLotRepository lotRepository,
                            WaferRepository waferRepository, ProductionBatchRepository batchRepository,
                            EquipmentRepository equipmentRepository, EquipmentTelemetryRepository telemetryRepository,
                            InspectionRepository inspectionRepository, DefectRepository defectRepository,
                            QualityIncidentRepository incidentRepository, AiClient aiClient,
                            com.wafermind.service.AiMetadataCache aiMetadataCache) {
        this.properties = properties;
        this.lotRepository = lotRepository;
        this.waferRepository = waferRepository;
        this.batchRepository = batchRepository;
        this.equipmentRepository = equipmentRepository;
        this.telemetryRepository = telemetryRepository;
        this.inspectionRepository = inspectionRepository;
        this.defectRepository = defectRepository;
        this.incidentRepository = incidentRepository;
        this.aiClient = aiClient;
        this.aiMetadataCache = aiMetadataCache;
    }

    @GetMapping("/meta")
    public MetaResponse meta() {
        long synthetic = lotRepository.countBySyntheticTrue() + waferRepository.countBySyntheticTrue()
                + batchRepository.countBySyntheticTrue() + equipmentRepository.countBySyntheticTrue()
                + telemetryRepository.countBySyntheticTrue() + inspectionRepository.countBySyntheticTrue()
                + defectRepository.countBySyntheticTrue() + incidentRepository.countBySyntheticTrue();
        Map<String, Long> counts = new LinkedHashMap<>();
        counts.put("lots", lotRepository.count());
        counts.put("wafers", waferRepository.count());
        counts.put("batches", batchRepository.count());
        counts.put("equipment", equipmentRepository.count());
        counts.put("inspections", inspectionRepository.count());
        return new MetaResponse("WaferMind AI", "1.0.0", properties.getDemo().isEnabled(),
                properties.getAi().isEnabled(), synthetic, Instant.now(), counts);
    }

    @GetMapping("/ai/health")
    public Map<String, Object> aiHealth() {
        try {
            return aiClient.health();
        } catch (AiUnavailableException e) {
            return Map.of("status", "unavailable", "message", e.getMessage());
        }
    }

    @GetMapping("/ai/models")
    public Map<String, Object> aiModels() {
        return aiMetadataCache.models();
    }
}
