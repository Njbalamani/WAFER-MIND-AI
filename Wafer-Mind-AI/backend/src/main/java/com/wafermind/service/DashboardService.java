package com.wafermind.service;

import com.wafermind.config.WaferMindProperties;
import com.wafermind.domain.Defect;
import com.wafermind.domain.DomainEnums.EquipmentStatus;
import com.wafermind.domain.DomainEnums.IncidentStatus;
import com.wafermind.domain.DomainEnums.InspectionStatus;
import com.wafermind.domain.DomainEnums.LotStatus;
import com.wafermind.domain.DomainEnums.RecommendationStatus;
import com.wafermind.domain.Equipment;
import com.wafermind.domain.QualityIncident;
import com.wafermind.domain.WaferLot;
import com.wafermind.domain.YieldPrediction;
import com.wafermind.repo.DefectRepository;
import com.wafermind.repo.EquipmentRepository;
import com.wafermind.repo.InspectionRepository;
import com.wafermind.repo.ProcessRecommendationRepository;
import com.wafermind.repo.QualityIncidentRepository;
import com.wafermind.repo.WaferLotRepository;
import com.wafermind.repo.WaferRepository;
import com.wafermind.repo.YieldPredictionRepository;
import com.wafermind.web.Dtos.DashboardSummary;
import com.wafermind.web.Dtos.EquipmentHealthPoint;
import com.wafermind.web.Dtos.IncidentView;
import com.wafermind.web.Dtos.RecommendationView;
import com.wafermind.web.Dtos.YieldTrendPoint;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class DashboardService {
    private final WaferLotRepository lotRepository;
    private final WaferRepository waferRepository;
    private final InspectionRepository inspectionRepository;
    private final DefectRepository defectRepository;
    private final EquipmentRepository equipmentRepository;
    private final YieldPredictionRepository yieldRepository;
    private final QualityIncidentRepository incidentRepository;
    private final ProcessRecommendationRepository recommendationRepository;
    private final WaferMindProperties properties;
    private final ViewMapper mapper;

    public DashboardService(WaferLotRepository lotRepository, WaferRepository waferRepository,
                            InspectionRepository inspectionRepository, DefectRepository defectRepository,
                            EquipmentRepository equipmentRepository, YieldPredictionRepository yieldRepository,
                            QualityIncidentRepository incidentRepository,
                            ProcessRecommendationRepository recommendationRepository,
                            WaferMindProperties properties, ViewMapper mapper) {
        this.lotRepository = lotRepository;
        this.waferRepository = waferRepository;
        this.inspectionRepository = inspectionRepository;
        this.defectRepository = defectRepository;
        this.equipmentRepository = equipmentRepository;
        this.yieldRepository = yieldRepository;
        this.incidentRepository = incidentRepository;
        this.recommendationRepository = recommendationRepository;
        this.properties = properties;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public DashboardSummary summary() {
        List<WaferLot> lots = lotRepository.findAllByOrderByCreatedAtDesc();
        List<Equipment> equipment = equipmentRepository.findAllByOrderByEquipmentCodeAsc();
        List<YieldPrediction> predictions = yieldRepository.findAllByOrderByCreatedAtDesc();
        List<QualityIncident> incidents = incidentRepository.findAllByOrderByOpenedAtDesc();

        long lotsInProgress = lots.stream()
                .filter(l -> l.getStatus() == LotStatus.CREATED || l.getStatus() == LotStatus.IN_PROGRESS)
                .count();
        long openInspections = inspectionRepository.countByStatusIn(EnumSet.of(
                InspectionStatus.PENDING_AI, InspectionStatus.NEEDS_REVIEW, InspectionStatus.AI_UNAVAILABLE));
        long openIncidents = incidentRepository.countByStatusNotIn(
                EnumSet.of(IncidentStatus.RESOLVED, IncidentStatus.CLOSED));
        long equipmentAtRisk = equipment.stream().filter(e -> e.getStatus() == EquipmentStatus.DOWN
                || e.getRiskScore() >= 60 || e.getHealthScore() < 40).count();
        long pendingRecommendations = recommendationRepository
                .findByStatusOrderByCreatedAtDesc(RecommendationStatus.PENDING_APPROVAL).size();

        Instant sevenDaysAgo = Instant.now().minus(7, ChronoUnit.DAYS);
        List<Defect> recentDefects = defectRepository.findByCreatedAtAfter(sevenDaysAgo);
        Map<String, Long> defectDistribution = new LinkedHashMap<>();
        recentDefects.stream().collect(java.util.stream.Collectors.groupingBy(
                        d -> d.getDefectType() == null ? "UNKNOWN" : d.getDefectType(),
                        java.util.stream.Collectors.counting()))
                .entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .forEach(e -> defectDistribution.put(e.getKey(), e.getValue()));

        Map<String, Long> stageDistribution = new LinkedHashMap<>();
        lots.stream().collect(java.util.stream.Collectors.groupingBy(
                        l -> l.getCurrentStage().name(), java.util.stream.Collectors.counting()))
                .forEach(stageDistribution::put);

        Map<java.util.UUID, YieldPrediction> latestByLot = new LinkedHashMap<>();
        for (YieldPrediction prediction : predictions) {
            latestByLot.putIfAbsent(prediction.getLot().getId(), prediction);
        }
        List<YieldPrediction> latest = new ArrayList<>(latestByLot.values());
        latest.sort(Comparator.comparing(YieldPrediction::getCreatedAt));
        List<YieldTrendPoint> trend = latest.stream()
                .map(p -> new YieldTrendPoint(p.getLot().getLotCode(), p.getPredictedYield(), p.getLowerBound(),
                        p.getUpperBound(), p.getConfidence(), p.isAdvisoryOnly()))
                .toList();
        double averageYield = latest.stream().mapToDouble(YieldPrediction::getPredictedYield).average().orElse(0);

        List<EquipmentHealthPoint> equipmentHealth = equipment.stream()
                .map(e -> new EquipmentHealthPoint(e.getId(), e.getEquipmentCode(), e.getName(), e.getStatus(),
                        e.getHealthScore(), e.getRiskScore(), e.getUtilizationPercent()))
                .toList();

        List<IncidentView> recentIncidents = incidents.stream().limit(5).map(mapper::incident).toList();
        List<RecommendationView> recentRecommendations = recommendationRepository.findAllByOrderByCreatedAtDesc()
                .stream().limit(5).map(mapper::recommendation).toList();

        return new DashboardSummary(Instant.now(), properties.getDemo().isEnabled(), lotsInProgress,
                waferRepository.count(), openInspections, round(averageYield), openIncidents, equipmentAtRisk,
                recentDefects.size(), pendingRecommendations, trend, equipmentHealth, recentIncidents,
                recentRecommendations, defectDistribution, stageDistribution);
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
