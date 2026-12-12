package com.wafermind.service;

import com.wafermind.domain.Defect;
import com.wafermind.domain.DefectImage;
import com.wafermind.domain.Equipment;
import com.wafermind.domain.EquipmentTelemetry;
import com.wafermind.domain.Inspection;
import com.wafermind.domain.MaintenanceRecord;
import com.wafermind.domain.ProcessParameter;
import com.wafermind.domain.ProcessRecommendation;
import com.wafermind.domain.ProcessRun;
import com.wafermind.domain.ProductionBatch;
import com.wafermind.domain.QualityIncident;
import com.wafermind.domain.Wafer;
import com.wafermind.domain.WaferLot;
import com.wafermind.domain.YieldPrediction;
import com.wafermind.util.Json;
import com.wafermind.web.Dtos.BatchView;
import com.wafermind.web.Dtos.DefectView;
import com.wafermind.web.Dtos.EquipmentView;
import com.wafermind.web.Dtos.ImageRef;
import com.wafermind.web.Dtos.IncidentView;
import com.wafermind.web.Dtos.InspectionView;
import com.wafermind.web.Dtos.LotView;
import com.wafermind.web.Dtos.MaintenanceView;
import com.wafermind.web.Dtos.ParameterView;
import com.wafermind.web.Dtos.ProcessRunView;
import com.wafermind.web.Dtos.ProcessView;
import com.wafermind.web.Dtos.RecommendationView;
import com.wafermind.web.Dtos.TelemetryView;
import com.wafermind.web.Dtos.WaferView;
import com.wafermind.web.Dtos.YieldPredictionView;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

@Component
public class ViewMapper {
    private final Json json;

    public ViewMapper(Json json) {
        this.json = json;
    }

    public LotView lot(WaferLot lot, long waferCount, Double latestYield, Double latestConfidence,
                       long openIncidents) {
        return new LotView(lot.getId(), lot.getLotCode(), lot.getProductCode(), lot.getProductName(),
                lot.getQuantity(), lot.getStatus(), lot.getCurrentStage(), lot.isSynthetic(), lot.getNotes(),
                lot.getCreatedAt(), lot.getUpdatedAt(), waferCount, latestYield, latestConfidence, openIncidents);
    }

    public WaferView wafer(Wafer wafer, long defectCount, long openDefects, Instant lastInspectionAt) {
        return new WaferView(wafer.getId(), wafer.getWaferCode(), wafer.getLot().getId(), wafer.getLot().getLotCode(),
                wafer.getSlotNumber(), wafer.getDiameterMm(), wafer.getStatus(), wafer.getCurrentStage(),
                wafer.getDieGridSize(), wafer.isSynthetic(), wafer.getNotes(), defectCount, openDefects,
                lastInspectionAt);
    }

    public BatchView batch(ProductionBatch batch) {
        return new BatchView(batch.getId(), batch.getBatchCode(), batch.getLot().getId(), batch.getLot().getLotCode(),
                batch.getLine(), batch.getStatus(), batch.getPlannedQuantity(), batch.getCompletedQuantity(),
                batch.getStartedAt(), batch.getEndedAt(), batch.isSynthetic(), batch.getCreatedAt());
    }

    public ProcessView process(com.wafermind.domain.ManufacturingProcess process) {
        return new ProcessView(process.getId(), process.getCode(), process.getName(), process.getProcessType(),
                process.getDescription(), json.parse(process.getTargetParametersJson()), process.isSynthetic());
    }

    public ParameterView parameter(ProcessParameter parameter) {
        return new ParameterView(parameter.getId(), parameter.getParameterName(), parameter.getValue(),
                parameter.getUnit(), parameter.getLowerLimit(), parameter.getUpperLimit(), parameter.isWithinSpec(),
                parameter.getRecordedAt());
    }

    public ProcessRunView run(ProcessRun run, List<ProcessParameter> parameters) {
        long outOfSpec = parameters.stream().filter(p -> !p.isWithinSpec()).count();
        return new ProcessRunView(run.getId(), run.getRunCode(), run.getProcess().getId(), run.getProcess().getCode(),
                run.getProcess().getName(), run.getLot().getId(), run.getLot().getLotCode(),
                run.getBatch() == null ? null : run.getBatch().getId(),
                run.getBatch() == null ? null : run.getBatch().getBatchCode(),
                run.getEquipment() == null ? null : run.getEquipment().getId(),
                run.getEquipment() == null ? null : run.getEquipment().getEquipmentCode(),
                run.getStage(), run.getStatus(), run.getStartedAt(), run.getCompletedAt(),
                run.getOperator() == null ? null : run.getOperator().getDisplayName(), run.getNotes(),
                run.isSynthetic(), parameters.stream().map(this::parameter).toList(), outOfSpec);
    }

    public EquipmentView equipment(Equipment equipment, Instant latestTelemetryAt, long openMaintenance) {
        return new EquipmentView(equipment.getId(), equipment.getEquipmentCode(), equipment.getName(),
                equipment.getEquipmentType(), equipment.getLocation(), equipment.getStatus(),
                equipment.getUtilizationPercent(), equipment.getHealthScore(), equipment.getRiskScore(),
                equipment.getRiskAssessedAt(), equipment.isSynthetic(), latestTelemetryAt, openMaintenance);
    }

    public TelemetryView telemetry(EquipmentTelemetry telemetry) {
        return new TelemetryView(telemetry.getId(), telemetry.getRecordedAt(), telemetry.getSensorName(),
                telemetry.getValue(), telemetry.getUnit(), telemetry.getStatus(), telemetry.isSynthetic());
    }

    public InspectionView inspection(Inspection inspection, DefectImage image) {
        ImageRef ref = image == null ? null : new ImageRef(image.getId(),
                "/api/inspections/images/" + image.getId(), image.getOriginalFilename(), image.getContentType(),
                image.getSizeBytes(), image.isSynthetic());
        return new InspectionView(inspection.getId(), inspection.getInspectionCode(), inspection.getWafer().getId(),
                inspection.getWafer().getWaferCode(), inspection.getWafer().getLot().getId(),
                inspection.getWafer().getLot().getLotCode(),
                inspection.getEquipment() == null ? null : inspection.getEquipment().getId(),
                inspection.getEquipment() == null ? null : inspection.getEquipment().getEquipmentCode(),
                inspection.getStatus(), inspection.getSource(), inspection.getModelVersion(),
                inspection.getAiConfidence(), inspection.getPredictedClass(), inspection.getDefectCount(),
                inspection.getSummary(), inspection.isRequiresReview(), inspection.isSynthetic(),
                inspection.getCreatedBy() == null ? null : inspection.getCreatedBy().getDisplayName(),
                inspection.getReviewedBy() == null ? null : inspection.getReviewedBy().getDisplayName(),
                inspection.getReviewedAt(), inspection.getReviewNotes(), inspection.getCreatedAt(), ref);
    }

    public DefectView defect(Defect defect) {
        return new DefectView(defect.getId(), defect.getDefectType(), defect.getCoordinateX(),
                defect.getCoordinateY(), defect.getSizeMicrons(), defect.getSeverity(), defect.getConfidence(),
                defect.getStatus().name(), defect.getSource(), defect.getNotes(), defect.isSynthetic());
    }

    public YieldPredictionView yield(YieldPrediction prediction) {
        return new YieldPredictionView(prediction.getId(), prediction.getLot().getId(),
                prediction.getLot().getLotCode(),
                prediction.getBatch() == null ? null : prediction.getBatch().getId(),
                prediction.getBatch() == null ? null : prediction.getBatch().getBatchCode(),
                prediction.getWafer() == null ? null : prediction.getWafer().getId(),
                prediction.getWafer() == null ? null : prediction.getWafer().getWaferCode(),
                prediction.getPredictedYield(), prediction.getLowerBound(), prediction.getUpperBound(),
                prediction.getConfidence(), prediction.getModelVersion(), prediction.isAdvisoryOnly(),
                json.parse(prediction.getFactorsJson()), prediction.getSummary(),
                prediction.getCreatedBy() == null ? null : prediction.getCreatedBy().getDisplayName(),
                prediction.isSynthetic(), prediction.getCreatedAt());
    }

    public RecommendationView recommendation(ProcessRecommendation recommendation) {
        return new RecommendationView(recommendation.getId(), recommendation.getProcessRun().getId(),
                recommendation.getProcessRun().getRunCode(), recommendation.getProcessRun().getLot().getId(),
                recommendation.getProcessRun().getLot().getLotCode(), recommendation.getTitle(),
                recommendation.getRationale(), json.parse(recommendation.getEvidenceJson()),
                json.parse(recommendation.getConstraintsJson()), json.parse(recommendation.getExpectedImpactJson()),
                recommendation.getStatus(), recommendation.getModelVersion(),
                recommendation.isRequiresHumanApproval(),
                recommendation.getCreatedBy() == null ? null : recommendation.getCreatedBy().getDisplayName(),
                recommendation.getReviewedBy() == null ? null : recommendation.getReviewedBy().getDisplayName(),
                recommendation.getReviewedAt(), recommendation.getDecisionNotes(), recommendation.isSynthetic(),
                recommendation.getCreatedAt());
    }

    public IncidentView incident(QualityIncident incident) {
        return new IncidentView(incident.getId(), incident.getIncidentCode(), incident.getTitle(),
                incident.getDescription(), incident.getSeverity(), incident.getStatus(),
                incident.getLot() == null ? null : incident.getLot().getId(),
                incident.getLot() == null ? null : incident.getLot().getLotCode(),
                incident.getWafer() == null ? null : incident.getWafer().getId(),
                incident.getWafer() == null ? null : incident.getWafer().getWaferCode(),
                incident.getAssignedTo() == null ? null : incident.getAssignedTo().getDisplayName(),
                incident.getContainment(), incident.getResolution(), incident.getOpenedAt(), incident.getClosedAt(),
                incident.isSynthetic(), incident.getCreatedAt(), incident.getUpdatedAt(), incident.getVersion());
    }

    public MaintenanceView maintenance(MaintenanceRecord record) {
        return new MaintenanceView(record.getId(), record.getEquipment().getId(),
                record.getEquipment().getEquipmentCode(), record.getRecordType(), record.getDescription(),
                record.getStatus(), record.getScheduledFor(), record.getStartedAt(), record.getCompletedAt(),
                record.getDowntimeMinutes(),
                record.getPerformedBy() == null ? null : record.getPerformedBy().getDisplayName(),
                record.getNotes(), record.isSynthetic(), record.getCreatedAt());
    }
}
