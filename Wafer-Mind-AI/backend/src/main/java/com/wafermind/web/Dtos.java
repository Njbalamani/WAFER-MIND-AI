package com.wafermind.web;

import com.wafermind.domain.DomainEnums.BatchStatus;
import com.wafermind.domain.DomainEnums.DefectSeverity;
import com.wafermind.domain.DomainEnums.EquipmentStatus;
import com.wafermind.domain.DomainEnums.IncidentStatus;
import com.wafermind.domain.DomainEnums.InspectionStatus;
import com.wafermind.domain.DomainEnums.LotStatus;
import com.wafermind.domain.DomainEnums.MaintenanceStatus;
import com.wafermind.domain.DomainEnums.ProcessRunStatus;
import com.wafermind.domain.DomainEnums.RecommendationStatus;
import com.wafermind.domain.DomainEnums.Role;
import com.wafermind.domain.DomainEnums.WaferStage;
import com.wafermind.domain.DomainEnums.WaferStatus;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class Dtos {
    private Dtos() {
    }

    public record LoginRequest(
            @NotBlank @Size(max = 60) String username,
            @NotBlank @Size(max = 200) String password) {
    }

    public record LoginResponse(String token, String tokenType, long expiresInSeconds, UserView user) {
    }

    public record UserView(UUID id, String username, String displayName, String email, Role role,
                           boolean enabled, boolean synthetic, Instant lastLoginAt, Instant createdAt) {
    }

    public record UserCreateRequest(
            @NotBlank @Size(min = 3, max = 60) String username,
            @NotBlank @Size(min = 12, max = 120) String password,
            @NotBlank @Size(max = 120) String displayName,
            @Email @Size(max = 160) String email,
            @NotNull Role role) {
    }

    public record UserUpdateRequest(String displayName, @Email @Size(max = 160) String email, Role role, Boolean enabled) {
    }

    public record MetaResponse(String application, String version, boolean demoData, boolean aiEnabled,
                               long syntheticRecords, Instant serverTime, Map<String, Long> counts) {
    }

    public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {
    }

    public record LotView(UUID id, String lotCode, String productCode, String productName, int quantity,
                          LotStatus status, WaferStage currentStage, boolean synthetic, String notes,
                          Instant createdAt, Instant updatedAt, long waferCount, Double latestYield,
                          Double latestYieldConfidence, long openIncidents) {
    }

    public record WaferView(UUID id, String waferCode, UUID lotId, String lotCode, int slotNumber, int diameterMm,
                            WaferStatus status, WaferStage currentStage, int dieGridSize, boolean synthetic,
                            String notes, long defectCount, long openDefects, Instant lastInspectionAt) {
    }

    public record BatchView(UUID id, String batchCode, UUID lotId, String lotCode, String line, BatchStatus status,
                            int plannedQuantity, int completedQuantity, Instant startedAt, Instant endedAt,
                            boolean synthetic, Instant createdAt) {
    }

    public record ProcessView(UUID id, String code, String name, String processType, String description,
                              Object targetParameters, boolean synthetic) {
    }

    public record ParameterView(UUID id, String name, double value, String unit, Double lowerLimit,
                                Double upperLimit, boolean withinSpec, Instant recordedAt) {
    }

    public record ProcessRunView(UUID id, String runCode, UUID processId, String processCode, String processName,
                                 UUID lotId, String lotCode, UUID batchId, String batchCode, UUID equipmentId,
                                 String equipmentCode, WaferStage stage, ProcessRunStatus status, Instant startedAt,
                                 Instant completedAt, String operator, String notes, boolean synthetic,
                                 List<ParameterView> parameters, long outOfSpecCount) {
    }

    public record EquipmentView(UUID id, String equipmentCode, String name, String equipmentType, String location,
                                EquipmentStatus status, double utilizationPercent, double healthScore,
                                double riskScore, Instant riskAssessedAt, boolean synthetic, Instant latestTelemetryAt,
                                long openMaintenance) {
    }

    public record TelemetryView(UUID id, Instant recordedAt, String sensorName, double value, String unit,
                                String status, boolean synthetic) {
    }

    public record ImageRef(UUID id, String url, String originalFilename, String contentType, long sizeBytes,
                           boolean synthetic) {
    }

    public record InspectionView(UUID id, String inspectionCode, UUID waferId, String waferCode, UUID lotId,
                                 String lotCode, UUID equipmentId, String equipmentCode, InspectionStatus status,
                                 String source, String modelVersion, Double aiConfidence, String predictedClass,
                                 int defectCount, String summary, boolean requiresReview, boolean synthetic,
                                 String createdBy, String reviewedBy, Instant reviewedAt, String reviewNotes,
                                 Instant createdAt, ImageRef image) {
    }

    public record InspectionDetail(InspectionView inspection, List<DefectView> defects) {
    }

    public record WaferDetail(WaferView wafer, LotView lot, List<InspectionView> inspections,
                              List<DefectView> defects, List<YieldPredictionView> yieldPredictions) {
    }

    public record DefectView(UUID id, String defectType, double x, double y, double sizeMicrons,
                             DefectSeverity severity, double confidence, String status, String source,
                             String notes, boolean synthetic) {
    }

    public record YieldPredictionView(UUID id, UUID lotId, String lotCode, UUID batchId, String batchCode,
                                      UUID waferId, String waferCode, double predictedYield, double lowerBound,
                                      double upperBound, double confidence, String modelVersion,
                                      boolean advisoryOnly, Object factors, String summary, String createdBy,
                                      boolean synthetic, Instant createdAt) {
    }

    public record RecommendationView(UUID id, UUID runId, String runCode, UUID lotId, String lotCode, String title,
                                     String rationale, Object evidence, Object constraints, Object expectedImpact,
                                     RecommendationStatus status, String modelVersion,
                                     boolean requiresHumanApproval, String createdBy, String reviewedBy,
                                     Instant reviewedAt, String decisionNotes, boolean synthetic, Instant createdAt) {
    }

    public record IncidentView(UUID id, String incidentCode, String title, String description,
                               DefectSeverity severity, IncidentStatus status, UUID lotId, String lotCode,
                               UUID waferId, String waferCode, String assignedTo, String containment,
                               String resolution, Instant openedAt, Instant closedAt, boolean synthetic,
                               Instant createdAt, Instant updatedAt, long version) {
    }

    public record AuditView(UUID id, String actorUsername, String action, String entityType, String entityId,
                            String beforeState, String afterState, String ipAddress, String userAgent,
                            Instant createdAt) {
    }

    public record MaintenanceView(UUID id, UUID equipmentId, String equipmentCode, String recordType,
                                  String description, MaintenanceStatus status, Instant scheduledFor,
                                  Instant startedAt, Instant completedAt, int downtimeMinutes, String performedBy,
                                  String notes, boolean synthetic, Instant createdAt) {
    }

    public record TraceabilityView(WaferView wafer, LotView lot, List<BatchView> batches,
                                   List<ProcessRunView> processRuns, List<InspectionDetail> inspections,
                                   List<YieldPredictionView> yieldPredictions, List<IncidentView> incidents,
                                   List<AuditView> auditTrail) {
    }

    public record YieldTrendPoint(String label, double predictedYield, double lowerBound, double upperBound,
                                  double confidence, boolean advisoryOnly) {
    }

    public record EquipmentHealthPoint(UUID id, String equipmentCode, String name, EquipmentStatus status,
                                       double healthScore, double riskScore, double utilizationPercent) {
    }

    public record DashboardSummary(Instant generatedAt, boolean demoData, long lotsInProgress, long wafersTracked,
                                   long openInspections, double averagePredictedYield, long openIncidents,
                                   long equipmentAtRisk, long defectsLast7Days, long pendingRecommendations,
                                   List<YieldTrendPoint> yieldTrend, List<EquipmentHealthPoint> equipmentHealth,
                                   List<IncidentView> recentIncidents, List<RecommendationView> recentRecommendations,
                                   Map<String, Long> defectDistribution, Map<String, Long> stageDistribution) {
    }

    public record CreateLotRequest(
            @NotBlank @Size(max = 60) String lotCode,
            @NotBlank @Size(max = 60) String productCode,
            @NotBlank @Size(max = 160) String productName,
            @Min(1) @Max(500) int quantity,
            @Size(max = 2000) String notes) {
    }

    public record UpdateLotRequest(LotStatus status, WaferStage currentStage, @Size(max = 2000) String notes) {
    }

    public record CreateBatchRequest(
            @NotNull UUID lotId,
            @NotBlank @Size(max = 60) String batchCode,
            @NotBlank @Size(max = 60) String line,
            @Min(1) @Max(500) int plannedQuantity) {
    }

    public record UpdateBatchRequest(BatchStatus status, @Min(0) @Max(500) Integer completedQuantity) {
    }

    public record ParameterInput(
            @NotBlank @Size(max = 80) String name,
            double value,
            @NotBlank @Size(max = 32) String unit,
            Double lowerLimit,
            Double upperLimit) {
    }

    public record CreateProcessRunRequest(
            @NotNull UUID processId,
            @NotNull UUID lotId,
            UUID batchId,
            UUID waferId,
            UUID equipmentId,
            @Size(max = 2000) String notes,
            List<ParameterInput> parameters) {
    }

    public record TelemetryInput(
            Instant recordedAt,
            @NotBlank @Size(max = 80) String sensorName,
            double value,
            @NotBlank @Size(max = 32) String unit,
            String status,
            @Size(max = 100) String externalId) {
    }

    public record TelemetryBatchRequest(
            @NotEmpty @Size(max = 500) List<TelemetryInput> samples) {
    }

    public record MaintenanceCreateRequest(
            @NotBlank @Size(max = 60) String recordType,
            @NotBlank @Size(max = 2000) String description,
            Instant scheduledFor,
            MaintenanceStatus status,
            @Min(0) int downtimeMinutes,
            @Size(max = 2000) String notes) {
    }

    public record ReviewRequest(
            @NotBlank String decision,
            String confirmedClass,
            @Size(max = 2000) String notes,
            List<DefectDraft> defects) {
    }

    public record DefectDraft(
            @NotBlank @Size(max = 60) String defectType,
            @DecimalMin("0") @DecimalMax("1") double x,
            @DecimalMin("0") @DecimalMax("1") double y,
            @DecimalMin("0") double sizeMicrons,
            DefectSeverity severity,
            Double confidence,
            String status,
            @Size(max = 500) String notes) {
    }

    public record YieldRequest(UUID lotId, UUID batchId, UUID waferId) {
    }

    public record IncidentCreateRequest(
            @NotBlank @Size(max = 200) String title,
            @NotBlank @Size(max = 4000) String description,
            @NotNull DefectSeverity severity,
            UUID lotId,
            UUID waferId,
            UUID assignedToId,
            @Size(max = 4000) String containment) {
    }

    public record IncidentUpdateRequest(
            IncidentStatus status,
            DefectSeverity severity,
            @Size(max = 4000) String containment,
            @Size(max = 4000) String resolution,
            UUID assignedToId) {
    }

    public record RecommendationGenerateRequest(
            @NotNull UUID processRunId,
            Object targets,
            Object constraints) {
    }

    public record RecommendationDecisionRequest(
            @NotNull Boolean approve,
            @Size(max = 2000) String notes) {
    }

    public record ProcessComparison(List<ProcessRunView> runs, Map<String, Object> deviations) {
    }

    public record EquipmentRiskView(EquipmentView equipment, Object assessment) {
    }

    public record EquipmentDetail(EquipmentView equipment, List<TelemetryView> telemetry,
                                  List<MaintenanceView> maintenance) {
    }

    public record YieldAnalytics(double averagePredictedYield, long predictionCount,
                                 List<YieldTrendPoint> trend, List<YieldPredictionView> latestByLot) {
    }
}
