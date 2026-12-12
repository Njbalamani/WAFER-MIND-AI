package com.wafermind.service;

import com.wafermind.ai.AiClient;
import com.wafermind.ai.AiDtos.YieldResult;
import com.wafermind.ai.AiUnavailableException;
import com.wafermind.domain.AppUser;
import com.wafermind.domain.Defect;
import com.wafermind.domain.DomainEnums.DefectSeverity;
import com.wafermind.domain.DomainEnums.LotStatus;
import com.wafermind.domain.Equipment;
import com.wafermind.domain.Inspection;
import com.wafermind.domain.ProcessParameter;
import com.wafermind.domain.ProductionBatch;
import com.wafermind.domain.Wafer;
import com.wafermind.domain.WaferLot;
import com.wafermind.domain.YieldPrediction;
import com.wafermind.repo.AppUserRepository;
import com.wafermind.repo.DefectRepository;
import com.wafermind.repo.EquipmentRepository;
import com.wafermind.repo.InspectionRepository;
import com.wafermind.repo.ProcessParameterRepository;
import com.wafermind.repo.WaferLotRepository;
import com.wafermind.repo.WaferRepository;
import com.wafermind.repo.YieldPredictionRepository;
import com.wafermind.security.AuthPrincipal;
import com.wafermind.util.Json;
import com.wafermind.web.ApiException;
import com.wafermind.web.Dtos.YieldAnalytics;
import com.wafermind.web.Dtos.YieldPredictionView;
import com.wafermind.web.Dtos.YieldRequest;
import com.wafermind.web.Dtos.YieldTrendPoint;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
public class YieldService {
    private final YieldPredictionRepository yieldRepository;
    private final WaferLotRepository lotRepository;
    private final WaferRepository waferRepository;
    private final InspectionRepository inspectionRepository;
    private final DefectRepository defectRepository;
    private final EquipmentRepository equipmentRepository;
    private final ProcessParameterRepository parameterRepository;
    private final AppUserRepository userRepository;
    private final WaferService waferService;
    private final AiClient aiClient;
    private final ViewMapper mapper;
    private final AuditService auditService;
    private final Json json;

    public YieldService(YieldPredictionRepository yieldRepository, WaferLotRepository lotRepository,
                        WaferRepository waferRepository, InspectionRepository inspectionRepository,
                        DefectRepository defectRepository, EquipmentRepository equipmentRepository,
                        ProcessParameterRepository parameterRepository, AppUserRepository userRepository,
                        WaferService waferService, AiClient aiClient, ViewMapper mapper, AuditService auditService,
                        Json json) {
        this.yieldRepository = yieldRepository;
        this.lotRepository = lotRepository;
        this.waferRepository = waferRepository;
        this.inspectionRepository = inspectionRepository;
        this.defectRepository = defectRepository;
        this.equipmentRepository = equipmentRepository;
        this.parameterRepository = parameterRepository;
        this.userRepository = userRepository;
        this.waferService = waferService;
        this.aiClient = aiClient;
        this.mapper = mapper;
        this.auditService = auditService;
        this.json = json;
    }

    @Transactional
    public YieldPredictionView predict(YieldRequest request, AuthPrincipal principal, HttpServletRequest httpRequest) {
        WaferLot lot;
        ProductionBatch batch = null;
        Wafer wafer = null;
        if (request.waferId() != null) {
            wafer = waferService.requireWafer(request.waferId());
            lot = wafer.getLot();
        } else if (request.batchId() != null) {
            batch = waferService.requireBatch(request.batchId());
            lot = batch.getLot();
        } else if (request.lotId() != null) {
            lot = waferService.requireLot(request.lotId());
        } else {
            throw ApiException.badRequest("Provide a lotId, batchId or waferId.");
        }

        Map<String, Object> features = buildFeatures(lot);
        YieldResult aiResult = null;
        boolean fallback = false;
        try {
            if (aiClient.enabled()) {
                aiResult = aiClient.predictYield(features);
            } else {
                fallback = true;
            }
        } catch (AiUnavailableException e) {
            fallback = true;
        }

        YieldPrediction prediction = new YieldPrediction();
        prediction.setLot(lot);
        prediction.setBatch(batch);
        prediction.setWafer(wafer);
        prediction.setSynthetic(lot.isSynthetic());
        prediction.setCreatedBy(principal == null ? null : userRepository.findById(principal.id()).orElse(null));

        if (aiResult != null && !fallback) {
            prediction.setPredictedYield(clampPercent(aiResult.predictedYieldPercent()));
            prediction.setLowerBound(clampPercent(aiResult.lowerBoundPercent()));
            prediction.setUpperBound(clampPercent(aiResult.upperBoundPercent()));
            prediction.setConfidence(clampUnit(aiResult.confidence()));
            prediction.setModelVersion(aiResult.modelVersion());
            prediction.setAdvisoryOnly(aiResult.advisoryOnly());
            prediction.setFactorsJson(json.write(aiResult.factors()));
            prediction.setSummary(aiResult.summary() + " " + safeDisclaimer(aiResult.disclaimer()));
        } else {
            applyFallback(prediction, features);
        }
        yieldRepository.save(prediction);
        YieldPredictionView view = mapper.yield(prediction);
        auditService.record("YIELD_PREDICTED", "YieldPrediction", prediction.getId().toString(), null, view,
                httpRequest);
        return view;
    }

    @Transactional(readOnly = true)
    public List<YieldPredictionView> list(UUID lotId) {
        List<YieldPrediction> predictions = lotId == null
                ? yieldRepository.findAllByOrderByCreatedAtDesc()
                : yieldRepository.findByLotIdOrderByCreatedAtDesc(lotId);
        return predictions.stream().map(mapper::yield).toList();
    }

    @Transactional(readOnly = true)
    public YieldPredictionView get(UUID id) {
        return mapper.yield(yieldRepository.findById(id).orElseThrow(() -> ApiException.notFound("Yield prediction")));
    }

    @Transactional(readOnly = true)
    public YieldAnalytics analytics() {
        List<YieldPrediction> all = yieldRepository.findAllByOrderByCreatedAtDesc();
        Map<UUID, YieldPrediction> latestByLot = new LinkedHashMap<>();
        for (YieldPrediction prediction : all) {
            latestByLot.putIfAbsent(prediction.getLot().getId(), prediction);
        }
        List<YieldPrediction> latest = new ArrayList<>(latestByLot.values());
        latest.sort(Comparator.comparing(YieldPrediction::getCreatedAt));
        List<YieldTrendPoint> trend = latest.stream()
                .map(p -> new YieldTrendPoint(p.getLot().getLotCode(), p.getPredictedYield(), p.getLowerBound(),
                        p.getUpperBound(), p.getConfidence(), p.isAdvisoryOnly()))
                .toList();
        double average = latest.stream().mapToDouble(YieldPrediction::getPredictedYield).average().orElse(0);
        List<YieldPredictionView> latestViews = latest.stream()
                .sorted(Comparator.comparing(YieldPrediction::getCreatedAt).reversed())
                .map(mapper::yield).toList();
        return new YieldAnalytics(average, all.size(), trend, latestViews);
    }

    private Map<String, Object> buildFeatures(WaferLot lot) {
        List<Wafer> wafers = waferRepository.findByLotIdOrderBySlotNumberAsc(lot.getId());
        int waferCount = Math.max(1, wafers.size());
        List<Defect> defects = defectRepository.findByWafer_Lot_Id(lot.getId());
        List<Inspection> inspections = inspectionRepository.findByWafer_Lot_Id(lot.getId());
        List<ProcessParameter> parameters = parameterRepository.findByProcessRun_Lot_Id(lot.getId());
        List<Equipment> equipment = equipmentRepository.findAll();

        double defectDensity = defects.size() / (double) waferCount;
        double severityIndex = defects.stream().mapToInt(this::severityWeight).average().orElse(0);
        long particleCount = defects.stream()
                .filter(d -> d.getDefectType() != null && d.getDefectType().toUpperCase(Locale.ROOT).contains("PARTICLE"))
                .count();
        long outOfSpec = parameters.stream().filter(p -> !p.isWithinSpec()).count();
        double outOfSpecRate = parameters.isEmpty() ? 0 : outOfSpec * 100.0 / parameters.size();
        double equipmentRisk = equipment.stream().mapToDouble(Equipment::getRiskScore).average().orElse(0);
        double equipmentHealth = equipment.stream().mapToDouble(Equipment::getHealthScore).average().orElse(100);
        double coverage = Math.min(100, inspections.size() * 100.0 / waferCount);
        double completion = (lot.getCurrentStage().ordinal() + 1) * 100.0 / 7.0;

        Double historical = historicalYield(lot);

        Map<String, Object> features = new LinkedHashMap<>();
        features.put("lotQuantity", lot.getQuantity());
        features.put("waferCount", waferCount);
        features.put("defectDensity", round(defectDensity));
        features.put("severityIndex", round(severityIndex));
        features.put("particleCount", particleCount);
        features.put("outOfSpecRatePercent", round(outOfSpecRate));
        features.put("equipmentRiskAverage", round(equipmentRisk));
        features.put("equipmentHealthAverage", round(equipmentHealth));
        features.put("inspectionCoveragePercent", round(coverage));
        features.put("processCompletionPercent", round(completion));
        features.put("historicalYieldPercent", historical == null ? null : round(historical));
        features.put("stage", lot.getCurrentStage().name());
        features.put("productCode", lot.getProductCode());
        features.put("syntheticInputs", lot.isSynthetic());
        return features;
    }

    private Double historicalYield(WaferLot lot) {
        LinkedHashSet<UUID> seen = new LinkedHashSet<>();
        List<Double> yields = new ArrayList<>();
        for (WaferLot other : lotRepository.findAll()) {
            if (other.getId().equals(lot.getId())
                    || !other.getProductCode().equalsIgnoreCase(lot.getProductCode())
                    || other.getStatus() != LotStatus.COMPLETED || !seen.add(other.getId())) {
                continue;
            }
            yieldRepository.findTopByLotIdOrderByCreatedAtDesc(other.getId())
                    .ifPresent(p -> yields.add(p.getPredictedYield()));
        }
        return yields.isEmpty() ? null : yields.stream().mapToDouble(Double::doubleValue).average().orElseThrow();
    }

    private void applyFallback(YieldPrediction prediction, Map<String, Object> features) {
        double defectDensity = number(features.get("defectDensity"));
        double severity = number(features.get("severityIndex"));
        double particles = number(features.get("particleCount"));
        double outOfSpec = number(features.get("outOfSpecRatePercent"));
        double equipmentRisk = number(features.get("equipmentRiskAverage"));
        double coverage = number(features.get("inspectionCoveragePercent"));
        double historical = features.get("historicalYieldPercent") == null
                ? 95.0 : number(features.get("historicalYieldPercent"));

        double base = historical * 0.55 + 43.0;
        double defectPenalty = Math.min(22, defectDensity * 1.2 + severity * 2.2 + particles * 0.12);
        double processPenalty = outOfSpec * 0.12;
        double equipmentPenalty = equipmentRisk * 0.06;
        double coverageAdjustment = (100 - coverage) * 0.02;
        double predicted = clampPercent(base - defectPenalty - processPenalty - equipmentPenalty - coverageAdjustment);
        double uncertainty = 4.0 + (100 - coverage) * 0.08;

        prediction.setPredictedYield(round(predicted));
        prediction.setLowerBound(round(clampPercent(predicted - uncertainty)));
        prediction.setUpperBound(round(clampPercent(predicted + uncertainty)));
        prediction.setConfidence(0.38);
        prediction.setModelVersion("local-fallback-1.0");
        prediction.setAdvisoryOnly(true);
        List<Map<String, Object>> factors = List.of(
                factor("defect density", -defectPenalty, "negative", "Defects per wafer reduce usable die area."),
                factor("defect severity", -severity * 2.2, "negative", "Higher severity defects carry larger yield risk."),
                factor("process out-of-spec rate", -processPenalty, "negative", "Parameters outside limits indicate drift."),
                factor("equipment risk", -equipmentPenalty, "negative", "Equipment risk can amplify process variation."),
                factor("inspection coverage", -coverageAdjustment, "negative", "Low coverage increases uncertainty."),
                factor("historical product yield", 0, "neutral", "Historical yield anchors the fallback estimate."));
        prediction.setFactorsJson(json.write(factors));
        prediction.setSummary("AI service was unavailable, so a deterministic fallback estimate was produced. "
                + "This is an advisory approximation, not a validated model prediction. Human review is required.");
    }

    private Map<String, Object> factor(String name, double impact, String direction, String explanation) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("name", name);
        map.put("impact", round(impact));
        map.put("direction", direction);
        map.put("explanation", explanation);
        return map;
    }

    private int severityWeight(Defect defect) {
        DefectSeverity severity = defect.getSeverity();
        return switch (severity) {
            case LOW -> 1;
            case MEDIUM -> 2;
            case HIGH -> 3;
            case CRITICAL -> 4;
        };
    }

    private String safeDisclaimer(String disclaimer) {
        return disclaimer == null ? "" : disclaimer;
    }

    private double number(Object value) {
        return value instanceof Number n ? n.doubleValue() : 0;
    }

    private double clampPercent(double value) {
        return Math.max(0, Math.min(100, value));
    }

    private double clampUnit(double value) {
        return Math.max(0, Math.min(1, value));
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
