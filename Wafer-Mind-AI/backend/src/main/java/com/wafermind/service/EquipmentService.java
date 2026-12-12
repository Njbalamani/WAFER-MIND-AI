package com.wafermind.service;

import com.wafermind.ai.AiClient;
import com.wafermind.ai.AiDtos.RiskResult;
import com.wafermind.ai.AiUnavailableException;
import com.wafermind.domain.DomainEnums.EquipmentStatus;
import com.wafermind.domain.DomainEnums.MaintenanceStatus;
import com.wafermind.domain.Equipment;
import com.wafermind.domain.EquipmentTelemetry;
import com.wafermind.domain.MaintenanceRecord;
import com.wafermind.repo.EquipmentRepository;
import com.wafermind.repo.EquipmentTelemetryRepository;
import com.wafermind.repo.MaintenanceRecordRepository;
import com.wafermind.web.ApiException;
import com.wafermind.web.Dtos.EquipmentDetail;
import com.wafermind.web.Dtos.EquipmentRiskView;
import com.wafermind.web.Dtos.EquipmentView;
import com.wafermind.web.Dtos.MaintenanceCreateRequest;
import com.wafermind.web.Dtos.MaintenanceView;
import com.wafermind.web.Dtos.TelemetryBatchRequest;
import com.wafermind.web.Dtos.TelemetryInput;
import com.wafermind.web.Dtos.TelemetryView;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class EquipmentService {
    private static final EnumSet<MaintenanceStatus> OPEN_MAINTENANCE =
            EnumSet.of(MaintenanceStatus.SCHEDULED, MaintenanceStatus.IN_PROGRESS);

    private final EquipmentRepository equipmentRepository;
    private final EquipmentTelemetryRepository telemetryRepository;
    private final MaintenanceRecordRepository maintenanceRepository;
    private final AiClient aiClient;
    private final ViewMapper mapper;
    private final AuditService auditService;

    public EquipmentService(EquipmentRepository equipmentRepository, EquipmentTelemetryRepository telemetryRepository,
                            MaintenanceRecordRepository maintenanceRepository, AiClient aiClient, ViewMapper mapper,
                            AuditService auditService) {
        this.equipmentRepository = equipmentRepository;
        this.telemetryRepository = telemetryRepository;
        this.maintenanceRepository = maintenanceRepository;
        this.aiClient = aiClient;
        this.mapper = mapper;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<EquipmentView> list() {
        return equipmentRepository.findAllByOrderByEquipmentCodeAsc().stream().map(this::equipmentView).toList();
    }

    @Transactional(readOnly = true)
    public EquipmentDetail detail(UUID id) {
        Equipment equipment = requireEquipment(id);
        List<EquipmentTelemetry> telemetry = telemetryRepository
                .findByEquipmentIdAndRecordedAtAfterOrderByRecordedAtAsc(id, Instant.now().minus(48, ChronoUnit.HOURS));
        List<MaintenanceRecord> maintenance = maintenanceRepository.findByEquipmentIdOrderByScheduledForDesc(id);
        return new EquipmentDetail(equipmentView(equipment),
                telemetry.stream().map(mapper::telemetry).toList(),
                maintenance.stream().map(mapper::maintenance).toList());
    }

    @Transactional(readOnly = true)
    public List<TelemetryView> telemetry(UUID equipmentId, int hours) {
        requireEquipment(equipmentId);
        int bounded = Math.min(Math.max(hours, 1), 168);
        return telemetryRepository.findByEquipmentIdAndRecordedAtAfterOrderByRecordedAtAsc(
                        equipmentId, Instant.now().minus(bounded, ChronoUnit.HOURS))
                .stream().map(mapper::telemetry).toList();
    }

    @Transactional
    public List<TelemetryView> ingest(UUID equipmentId, TelemetryBatchRequest request, HttpServletRequest httpRequest) {
        Equipment equipment = requireEquipment(equipmentId);
        List<TelemetryView> saved = new ArrayList<>();
        for (TelemetryInput input : request.samples()) {
            EquipmentTelemetry telemetry = new EquipmentTelemetry();
            telemetry.setEquipment(equipment);
            telemetry.setExternalId(input.externalId());
            telemetry.setRecordedAt(input.recordedAt() == null ? Instant.now() : input.recordedAt());
            telemetry.setSensorName(input.sensorName().trim());
            telemetry.setValue(input.value());
            telemetry.setUnit(input.unit().trim());
            telemetry.setStatus(input.status() == null ? "NOMINAL" : input.status());
            telemetry.setSynthetic(false);
            telemetryRepository.save(telemetry);
            saved.add(mapper.telemetry(telemetry));
        }
        auditService.record("TELEMETRY_INGESTED", "Equipment", equipment.getId().toString(), null,
                Map.of("samples", saved.size(), "source", "external-adapter"), httpRequest);
        return saved;
    }

    @Transactional
    public EquipmentRiskView assessRisk(UUID id, HttpServletRequest httpRequest) {
        Equipment equipment = requireEquipment(id);
        List<EquipmentTelemetry> telemetry = telemetryRepository
                .findTop500ByEquipmentIdOrderByRecordedAtDesc(id);
        if (telemetry.isEmpty()) {
            throw ApiException.badRequest("No telemetry is available for this equipment.");
        }
        Map<String, Object> payload = riskPayload(equipment, telemetry);
        RiskResult risk;
        try {
            risk = aiClient.equipmentRisk(payload);
        } catch (AiUnavailableException e) {
            throw ApiException.upstream(e.getMessage());
        }
        EquipmentView before = equipmentView(equipment);
        equipment.setRiskScore(risk.riskScore());
        equipment.setHealthScore(Math.max(0, Math.min(100, 100 - risk.riskScore())));
        equipment.setRiskAssessedAt(Instant.now());
        if (risk.riskScore() >= 85 && equipment.getStatus() == EquipmentStatus.UP) {
            equipment.setStatus(EquipmentStatus.MAINTENANCE);
        }
        equipmentRepository.save(equipment);
        auditService.record("EQUIPMENT_RISK_ASSESSED", "Equipment", equipment.getId().toString(), before,
                Map.of("riskResult", risk, "equipment", equipmentView(equipment)), httpRequest);
        return new EquipmentRiskView(equipmentView(equipment), risk);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> anomalies(UUID id, int hours) {
        Equipment equipment = requireEquipment(id);
        int bounded = Math.min(Math.max(hours, 1), 168);
        List<EquipmentTelemetry> telemetry = telemetryRepository
                .findByEquipmentIdAndRecordedAtAfterOrderByRecordedAtAsc(id, Instant.now().minus(bounded, ChronoUnit.HOURS));
        if (telemetry.isEmpty()) {
            throw ApiException.badRequest("No telemetry is available for this equipment.");
        }
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("equipmentCode", equipment.getEquipmentCode());
        payload.put("sensorSamples", telemetry.stream().map(t -> Map.of(
                "sensor", t.getSensorName(),
                "timestamp", t.getRecordedAt().toString(),
                "value", t.getValue(),
                "unit", t.getUnit())).toList());
        try {
            return aiClient.detectAnomalies(payload);
        } catch (AiUnavailableException e) {
            throw ApiException.upstream(e.getMessage());
        }
    }

    @Transactional
    public MaintenanceView createMaintenance(UUID equipmentId, MaintenanceCreateRequest request,
                                             HttpServletRequest httpRequest) {
        Equipment equipment = requireEquipment(equipmentId);
        MaintenanceRecord record = new MaintenanceRecord();
        record.setEquipment(equipment);
        record.setRecordType(request.recordType().trim());
        record.setDescription(request.description());
        record.setStatus(request.status() == null ? MaintenanceStatus.SCHEDULED : request.status());
        record.setScheduledFor(request.scheduledFor());
        record.setDowntimeMinutes(request.downtimeMinutes());
        record.setNotes(request.notes());
        record.setSynthetic(false);
        if (record.getStatus() == MaintenanceStatus.IN_PROGRESS) {
            record.setStartedAt(Instant.now());
            equipment.setStatus(EquipmentStatus.MAINTENANCE);
        }
        if (record.getStatus() == MaintenanceStatus.COMPLETED) {
            record.setCompletedAt(Instant.now());
        }
        maintenanceRepository.save(record);
        equipmentRepository.save(equipment);
        MaintenanceView view = mapper.maintenance(record);
        auditService.record("MAINTENANCE_CREATED", "MaintenanceRecord", record.getId().toString(), null, view,
                httpRequest);
        return view;
    }

    @Transactional
    public MaintenanceView updateMaintenance(UUID id, MaintenanceCreateRequest request, HttpServletRequest httpRequest) {
        MaintenanceRecord record = maintenanceRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Maintenance record"));
        MaintenanceView before = mapper.maintenance(record);
        if (request.status() != null) {
            record.setStatus(request.status());
            if (request.status() == MaintenanceStatus.IN_PROGRESS && record.getStartedAt() == null) {
                record.setStartedAt(Instant.now());
                record.getEquipment().setStatus(EquipmentStatus.MAINTENANCE);
            }
            if (request.status() == MaintenanceStatus.COMPLETED) {
                record.setCompletedAt(Instant.now());
                record.getEquipment().setStatus(EquipmentStatus.UP);
            }
        }
        if (request.description() != null) {
            record.setDescription(request.description());
        }
        if (request.notes() != null) {
            record.setNotes(request.notes());
        }
        if (request.downtimeMinutes() > 0) {
            record.setDowntimeMinutes(request.downtimeMinutes());
        }
        maintenanceRepository.save(record);
        equipmentRepository.save(record.getEquipment());
        MaintenanceView after = mapper.maintenance(record);
        auditService.record("MAINTENANCE_UPDATED", "MaintenanceRecord", record.getId().toString(), before, after,
                httpRequest);
        return after;
    }

    @Transactional(readOnly = true)
    public List<MaintenanceView> maintenanceList() {
        return maintenanceRepository.findAllByOrderByCreatedAtDesc().stream().map(mapper::maintenance).toList();
    }

    @Transactional(readOnly = true)
    public EquipmentView get(UUID id) {
        return equipmentView(requireEquipment(id));
    }

    Equipment requireEquipment(UUID id) {
        return equipmentRepository.findById(id).orElseThrow(() -> ApiException.notFound("Equipment"));
    }

    public EquipmentView equipmentView(Equipment equipment) {
        Instant latest = telemetryRepository.findTop500ByEquipmentIdOrderByRecordedAtDesc(equipment.getId())
                .stream().map(EquipmentTelemetry::getRecordedAt).max(Instant::compareTo).orElse(null);
        long open = maintenanceRepository.countByEquipmentIdAndStatusIn(equipment.getId(), OPEN_MAINTENANCE);
        return mapper.equipment(equipment, latest, open);
    }

    private Map<String, Object> riskPayload(Equipment equipment, List<EquipmentTelemetry> telemetry) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("equipmentCode", equipment.getEquipmentCode());
        payload.put("equipmentType", equipment.getEquipmentType());
        payload.put("utilizationPercent", equipment.getUtilizationPercent());
        payload.put("currentHealthScore", equipment.getHealthScore());
        payload.put("sensorSamples", telemetry.stream().map(t -> Map.of(
                "sensor", t.getSensorName(),
                "timestamp", t.getRecordedAt().toString(),
                "value", t.getValue(),
                "unit", t.getUnit(),
                "status", t.getStatus())).toList());
        return payload;
    }
}
