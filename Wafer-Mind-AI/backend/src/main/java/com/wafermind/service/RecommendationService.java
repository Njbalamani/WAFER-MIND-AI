package com.wafermind.service;

import com.wafermind.ai.AiClient;
import com.wafermind.ai.AiDtos.RecommendationItem;
import com.wafermind.ai.AiDtos.RecommendationResult;
import com.wafermind.ai.AiUnavailableException;
import com.wafermind.domain.AppUser;
import com.wafermind.domain.DomainEnums.RecommendationStatus;
import com.wafermind.domain.ProcessParameter;
import com.wafermind.domain.ProcessRecommendation;
import com.wafermind.domain.ProcessRun;
import com.wafermind.repo.AppUserRepository;
import com.wafermind.repo.ProcessParameterRepository;
import com.wafermind.repo.ProcessRecommendationRepository;
import com.wafermind.repo.YieldPredictionRepository;
import com.wafermind.security.AuthPrincipal;
import com.wafermind.util.Json;
import com.wafermind.web.ApiException;
import com.wafermind.web.Dtos.RecommendationDecisionRequest;
import com.wafermind.web.Dtos.RecommendationGenerateRequest;
import com.wafermind.web.Dtos.RecommendationView;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class RecommendationService {
    private final ProcessRecommendationRepository recommendationRepository;
    private final ProcessParameterRepository parameterRepository;
    private final YieldPredictionRepository yieldRepository;
    private final AppUserRepository userRepository;
    private final ProcessService processService;
    private final AiClient aiClient;
    private final ViewMapper mapper;
    private final AuditService auditService;
    private final Json json;

    public RecommendationService(ProcessRecommendationRepository recommendationRepository,
                                 ProcessParameterRepository parameterRepository,
                                 YieldPredictionRepository yieldRepository, AppUserRepository userRepository,
                                 ProcessService processService, AiClient aiClient, ViewMapper mapper,
                                 AuditService auditService, Json json) {
        this.recommendationRepository = recommendationRepository;
        this.parameterRepository = parameterRepository;
        this.yieldRepository = yieldRepository;
        this.userRepository = userRepository;
        this.processService = processService;
        this.aiClient = aiClient;
        this.mapper = mapper;
        this.auditService = auditService;
        this.json = json;
    }

    @Transactional(readOnly = true)
    public List<RecommendationView> list(RecommendationStatus status) {
        return (status == null ? recommendationRepository.findAllByOrderByCreatedAtDesc()
                : recommendationRepository.findByStatusOrderByCreatedAtDesc(status))
                .stream().map(mapper::recommendation).toList();
    }

    @Transactional(readOnly = true)
    public RecommendationView get(UUID id) {
        return mapper.recommendation(require(id));
    }

    @Transactional
    public List<RecommendationView> generate(RecommendationGenerateRequest request, AuthPrincipal principal,
                                             HttpServletRequest httpRequest) {
        ProcessRun run = processService.requireRun(request.processRunId());
        List<ProcessParameter> parameters = parameterRepository
                .findByProcessRunIdOrderByRecordedAtAsc(run.getId());
        Map<String, Object> current = new LinkedHashMap<>();
        parameters.forEach(p -> current.put(p.getParameterName(), p.getValue()));
        Object targets = request.targets() != null ? request.targets() : json.parse(run.getProcess().getTargetParametersJson());
        Object constraints = request.constraints();
        Double recentYield = yieldRepository.findTopByLotIdOrderByCreatedAtDesc(run.getLot().getId())
                .map(y -> y.getPredictedYield()).orElse(null);

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("processCode", run.getProcess().getCode());
        payload.put("processName", run.getProcess().getName());
        payload.put("processRunId", run.getId().toString());
        payload.put("lotCode", run.getLot().getLotCode());
        payload.put("stage", run.getStage().name());
        payload.put("currentParameters", current);
        payload.put("targets", targets);
        payload.put("constraints", constraints);
        payload.put("recentYieldPercent", recentYield);
        payload.put("equipmentHealth", run.getEquipment() == null ? null : run.getEquipment().getHealthScore());
        payload.put("approvalRequired", true);

        List<RecommendationView> saved = new ArrayList<>();
        RecommendationResult ai = null;
        try {
            if (aiClient.enabled()) {
                ai = aiClient.recommend(payload);
            }
        } catch (AiUnavailableException ignored) {
            ai = null;
        }
        if (ai != null) {
            for (RecommendationItem item : ai.recommendations()) {
                ProcessRecommendation entity = new ProcessRecommendation();
                entity.setProcessRun(run);
                entity.setTitle("Adjust " + item.parameter() + " to " + item.recommendedValue() + " " + item.unit());
                entity.setRationale(item.reason() + " " + ai.summary());
                Map<String, Object> evidence = new LinkedHashMap<>();
                evidence.put("items", item.evidence());
                evidence.put("currentValue", item.currentValue());
                evidence.put("recommendedValue", item.recommendedValue());
                evidence.put("disclaimer", ai.disclaimer());
                evidence.put("modelVersion", ai.modelVersion());
                entity.setEvidenceJson(json.write(evidence));
                entity.setConstraintsJson(json.write(item.bounds()));
                entity.setExpectedImpactJson(json.write(Map.of(
                        "expectedImpact", item.expectedImpact(),
                        "withinConstraints", item.withinConstraints())));
                entity.setStatus(RecommendationStatus.DRAFT);
                entity.setModelVersion(ai.modelVersion());
                entity.setRequiresHumanApproval(true);
                entity.setCreatedBy(user(principal));
                entity.setSynthetic(run.isSynthetic());
                recommendationRepository.save(entity);
                saved.add(mapper.recommendation(entity));
            }
        } else {
            saved.addAll(fallback(run, parameters, targets, constraints, principal));
        }
        auditService.record("RECOMMENDATION_GENERATED", "ProcessRun", run.getId().toString(), null,
                Map.of("count", saved.size(), "recommendationIds", saved.stream().map(RecommendationView::id).toList()),
                httpRequest);
        return saved;
    }

    @Transactional
    public RecommendationView submit(UUID id, HttpServletRequest httpRequest) {
        ProcessRecommendation recommendation = require(id);
        if (recommendation.getStatus() != RecommendationStatus.DRAFT) {
            throw ApiException.conflict("Only draft recommendations can be submitted for approval.");
        }
        RecommendationView before = mapper.recommendation(recommendation);
        recommendation.setStatus(RecommendationStatus.PENDING_APPROVAL);
        recommendationRepository.save(recommendation);
        RecommendationView after = mapper.recommendation(recommendation);
        auditService.record("RECOMMENDATION_SUBMITTED", "ProcessRecommendation", id.toString(), before, after,
                httpRequest);
        return after;
    }

    @Transactional
    public RecommendationView decide(UUID id, RecommendationDecisionRequest request, AuthPrincipal principal,
                                      HttpServletRequest httpRequest) {
        ProcessRecommendation recommendation = require(id);
        if (recommendation.getStatus() != RecommendationStatus.PENDING_APPROVAL) {
            throw ApiException.conflict("Only recommendations pending approval can be decided.");
        }
        RecommendationView before = mapper.recommendation(recommendation);
        recommendation.setStatus(Boolean.TRUE.equals(request.approve())
                ? RecommendationStatus.APPROVED : RecommendationStatus.REJECTED);
        recommendation.setReviewedBy(user(principal));
        recommendation.setReviewedAt(Instant.now());
        recommendation.setDecisionNotes(request.notes());
        recommendationRepository.save(recommendation);
        RecommendationView after = mapper.recommendation(recommendation);
        auditService.record(Boolean.TRUE.equals(request.approve()) ? "RECOMMENDATION_APPROVED"
                : "RECOMMENDATION_REJECTED", "ProcessRecommendation", id.toString(), before, after, httpRequest);
        return after;
    }

    private List<RecommendationView> fallback(ProcessRun run, List<ProcessParameter> parameters, Object targets,
                                              Object constraints, AuthPrincipal principal) {
        List<RecommendationView> saved = new ArrayList<>();
        if (!(targets instanceof Map<?, ?> targetMap)) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "ai_unavailable",
                    "AI service is unavailable and no target parameters are configured for a rule-based fallback.");
        }
        int created = 0;
        for (ProcessParameter parameter : parameters) {
            Object target = targetMap.get(parameter.getParameterName());
            if (!(target instanceof Number targetNumber) || created >= 3) {
                continue;
            }
            double targetValue = targetNumber.doubleValue();
            double current = parameter.getValue();
            if (Math.abs(current - targetValue) <= Math.max(0.0001, Math.abs(targetValue) * 0.01)) {
                continue;
            }
            double guard = Math.abs(current) * 0.1;
            double recommended = Math.max(current - guard, Math.min(current + guard, targetValue));
            double min = current - Math.abs(current) * 0.1;
            double max = current + Math.abs(current) * 0.1;
            if (constraints instanceof Map<?, ?> constraintMap) {
                Object bound = constraintMap.get(parameter.getParameterName());
                if (bound instanceof Map<?, ?> boundMap) {
                    Object lo = boundMap.get("min");
                    Object hi = boundMap.get("max");
                    if (lo instanceof Number n) {
                        min = n.doubleValue();
                    }
                    if (hi instanceof Number n) {
                        max = n.doubleValue();
                    }
                    recommended = Math.max(min, Math.min(max, recommended));
                }
            }
            ProcessRecommendation entity = new ProcessRecommendation();
            entity.setProcessRun(run);
            entity.setTitle("Review " + parameter.getParameterName() + " toward target " + targetValue + " "
                    + parameter.getUnit());
            entity.setRationale("AI service was unavailable. Deterministic rule-based analysis detected a gap between "
                    + "the measured value and the configured target. This suggestion is advisory and requires human "
                    + "engineering approval before any process change.");
            entity.setEvidenceJson(json.write(Map.of(
                    "items", List.of("Measured " + current + " " + parameter.getUnit(),
                            "Configured target " + targetValue + " " + parameter.getUnit(),
                            "Adjustment bounded by 10% guardrail and supplied constraints"),
                    "currentValue", current,
                    "recommendedValue", recommended,
                    "modelVersion", "local-rules-1.0")));
            entity.setConstraintsJson(json.write(Map.of("min", min, "max", max)));
            entity.setExpectedImpactJson(json.write(Map.of("expectedImpact", "Directional improvement only.",
                    "withinConstraints", true)));
            entity.setStatus(RecommendationStatus.DRAFT);
            entity.setModelVersion("local-rules-1.0");
            entity.setRequiresHumanApproval(true);
            entity.setCreatedBy(user(principal));
            entity.setSynthetic(run.isSynthetic());
            recommendationRepository.save(entity);
            saved.add(mapper.recommendation(entity));
            created++;
        }
        if (saved.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "ai_unavailable",
                    "AI service is unavailable and rule-based review found no actionable target gaps.");
        }
        return saved;
    }

    private ProcessRecommendation require(UUID id) {
        return recommendationRepository.findById(id).orElseThrow(() -> ApiException.notFound("Recommendation"));
    }

    private AppUser user(AuthPrincipal principal) {
        return principal == null ? null : userRepository.findById(principal.id()).orElse(null);
    }
}
