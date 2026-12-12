package com.wafermind.service;

import com.wafermind.ai.AiClient;
import com.wafermind.ai.AiDtos.Classification;
import com.wafermind.ai.AiDtos.LocalizedDefect;
import com.wafermind.ai.AiUnavailableException;
import com.wafermind.domain.AppUser;
import com.wafermind.domain.Defect;
import com.wafermind.domain.DefectImage;
import com.wafermind.domain.DomainEnums.DefectSeverity;
import com.wafermind.domain.DomainEnums.DefectStatus;
import com.wafermind.domain.DomainEnums.InspectionStatus;
import com.wafermind.domain.Equipment;
import com.wafermind.domain.Inspection;
import com.wafermind.domain.Wafer;
import com.wafermind.repo.AppUserRepository;
import com.wafermind.repo.DefectImageRepository;
import com.wafermind.repo.DefectRepository;
import com.wafermind.repo.EquipmentRepository;
import com.wafermind.repo.InspectionRepository;
import com.wafermind.repo.WaferRepository;
import com.wafermind.security.AuthPrincipal;
import com.wafermind.service.ImageStorageService.StoredImage;
import com.wafermind.web.ApiException;
import com.wafermind.web.Dtos.DefectDraft;
import com.wafermind.web.Dtos.DefectView;
import com.wafermind.web.Dtos.InspectionDetail;
import com.wafermind.web.Dtos.InspectionView;
import com.wafermind.web.Dtos.PageResponse;
import com.wafermind.web.Dtos.ReviewRequest;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
public class InspectionService {
    private final InspectionRepository inspectionRepository;
    private final DefectRepository defectRepository;
    private final DefectImageRepository imageRepository;
    private final WaferRepository waferRepository;
    private final EquipmentRepository equipmentRepository;
    private final AppUserRepository userRepository;
    private final ImageStorageService storage;
    private final AiClient aiClient;
    private final ViewMapper mapper;
    private final AuditService auditService;

    public InspectionService(InspectionRepository inspectionRepository, DefectRepository defectRepository,
                             DefectImageRepository imageRepository, WaferRepository waferRepository,
                             EquipmentRepository equipmentRepository, AppUserRepository userRepository,
                             ImageStorageService storage, AiClient aiClient, ViewMapper mapper,
                             AuditService auditService) {
        this.inspectionRepository = inspectionRepository;
        this.defectRepository = defectRepository;
        this.imageRepository = imageRepository;
        this.waferRepository = waferRepository;
        this.equipmentRepository = equipmentRepository;
        this.userRepository = userRepository;
        this.storage = storage;
        this.aiClient = aiClient;
        this.mapper = mapper;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public PageResponse<InspectionView> list(UUID waferId, InspectionStatus status, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100));
        Page<Inspection> inspections;
        if (waferId != null) {
            List<Inspection> all = inspectionRepository.findByWaferIdOrderByCreatedAtDesc(waferId);
            List<InspectionView> views = all.stream().map(this::view).toList();
            return new PageResponse<>(views, 0, views.size(), views.size(), 1);
        } else if (status != null) {
            inspections = inspectionRepository.findByStatusOrderByCreatedAtDesc(status, pageable);
        } else {
            inspections = inspectionRepository.findAllByOrderByCreatedAtDesc(pageable);
        }
        return new PageResponse<>(inspections.getContent().stream().map(this::view).toList(),
                inspections.getNumber(), inspections.getSize(), inspections.getTotalElements(),
                inspections.getTotalPages());
    }

    @Transactional(readOnly = true)
    public InspectionDetail detail(UUID id) {
        Inspection inspection = requireInspection(id);
        return detailOf(inspection);
    }

    @Transactional(readOnly = true)
    public List<InspectionDetail> compare(List<UUID> ids) {
        if (ids == null || ids.size() < 2 || ids.size() > 4) {
            throw ApiException.badRequest("Select between two and four inspections to compare.");
        }
        return ids.stream().map(id -> detailOf(requireInspection(id))).toList();
    }

    @Transactional
    public InspectionDetail create(UUID waferId, UUID equipmentId, MultipartFile file, AuthPrincipal principal,
                                   HttpServletRequest httpRequest) {
        Wafer wafer = waferRepository.findById(waferId).orElseThrow(() -> ApiException.notFound("Wafer"));
        Equipment equipment = equipmentId == null ? null : equipmentRepository.findById(equipmentId)
                .orElseThrow(() -> ApiException.notFound("Equipment"));
        AppUser user = principal == null ? null : userRepository.findById(principal.id()).orElse(null);
        StoredImage stored = storage.store(file);

        Inspection inspection = new Inspection();
        inspection.setInspectionCode("INS-" + System.currentTimeMillis());
        inspection.setWafer(wafer);
        inspection.setEquipment(equipment);
        inspection.setStatus(InspectionStatus.PENDING_AI);
        inspection.setSource("UPLOAD");
        inspection.setSummary("Inspection uploaded and queued for AI review.");
        inspection.setRequiresReview(true);
        inspection.setSynthetic(false);
        inspection.setCreatedBy(user);
        inspectionRepository.save(inspection);

        DefectImage image = new DefectImage();
        image.setInspection(inspection);
        image.setStorageKey(stored.storageKey());
        image.setOriginalFilename(stored.originalFilename());
        image.setContentType(stored.contentType());
        image.setSizeBytes(stored.sizeBytes());
        image.setSha256(stored.sha256());
        image.setSynthetic(false);
        imageRepository.save(image);

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (Exception e) {
            throw ApiException.badRequest("Uploaded image could not be read.");
        }
        analyze(inspection, image, bytes);
        inspectionRepository.save(inspection);
        InspectionDetail detail = detailOf(inspection);
        auditService.record("INSPECTION_CREATED", "Inspection", inspection.getId().toString(), null, detail,
                httpRequest);
        return detail;
    }

    @Transactional
    public InspectionDetail reanalyze(UUID id, HttpServletRequest httpRequest) {
        Inspection inspection = requireInspection(id);
        DefectImage image = imageRepository.findByInspectionId(id).stream().findFirst()
                .orElseThrow(() -> ApiException.notFound("Inspection image"));
        InspectionDetail before = detailOf(inspection);
        byte[] bytes;
        try {
            bytes = storage.load(image.getStorageKey()).getContentAsByteArray();
        } catch (Exception e) {
            throw ApiException.badRequest("Stored image could not be read.");
        }
        defectRepository.deleteAll(defectRepository.findByInspectionId(id).stream()
                .filter(d -> "AI".equals(d.getSource())).toList());
        analyze(inspection, image, bytes);
        inspectionRepository.save(inspection);
        InspectionDetail after = detailOf(inspection);
        auditService.record("INSPECTION_REANALYZED", "Inspection", inspection.getId().toString(), before, after,
                httpRequest);
        return after;
    }

    @Transactional
    public InspectionDetail review(UUID id, ReviewRequest request, AuthPrincipal principal,
                                   HttpServletRequest httpRequest) {
        Inspection inspection = requireInspection(id);
        InspectionDetail before = detailOf(inspection);
        AppUser reviewer = principal == null ? null : userRepository.findById(principal.id()).orElse(null);
        String decision = request.decision().trim().toUpperCase(Locale.ROOT);
        List<Defect> existing = defectRepository.findByInspectionId(id);

        switch (decision) {
            case "ACCEPT" -> {
                existing.forEach(d -> d.setStatus(DefectStatus.CONFIRMED));
                if (request.confirmedClass() != null && !request.confirmedClass().isBlank()) {
                    inspection.setPredictedClass(request.confirmedClass().trim());
                }
                inspection.setDefectCount(existing.size());
            }
            case "CORRECT" -> {
                if (request.confirmedClass() == null || request.confirmedClass().isBlank()) {
                    throw ApiException.badRequest("A confirmed class is required when correcting a result.");
                }
                existing.forEach(d -> d.setStatus(DefectStatus.DISMISSED));
                defectRepository.saveAll(existing);
                List<DefectDraft> drafts = request.defects() == null ? List.of() : request.defects();
                if (drafts.size() > 200) {
                    throw ApiException.badRequest("Too many defects in a single review.");
                }
                List<Defect> created = new ArrayList<>();
                for (DefectDraft draft : drafts) {
                    Defect defect = new Defect();
                    defect.setInspection(inspection);
                    defect.setWafer(inspection.getWafer());
                    defect.setDefectType(draft.defectType());
                    defect.setCoordinateX(clamp(draft.x()));
                    defect.setCoordinateY(clamp(draft.y()));
                    defect.setSizeMicrons(Math.max(0, draft.sizeMicrons()));
                    defect.setSeverity(draft.severity() == null ? DefectSeverity.LOW : draft.severity());
                    defect.setConfidence(draft.confidence() == null ? 1.0 : clamp(draft.confidence()));
                    defect.setStatus(DefectStatus.CONFIRMED);
                    defect.setSource("HUMAN");
                    defect.setNotes(draft.notes());
                    defect.setSynthetic(inspection.isSynthetic());
                    created.add(defectRepository.save(defect));
                }
                inspection.setPredictedClass(request.confirmedClass().trim());
                inspection.setDefectCount(created.size());
                inspection.setAiConfidence(1.0);
            }
            case "REJECT" -> {
                existing.forEach(d -> d.setStatus(DefectStatus.DISMISSED));
                defectRepository.saveAll(existing);
                inspection.setDefectCount(0);
                inspection.setPredictedClass(request.confirmedClass() == null ? "NONE" : request.confirmedClass());
                inspection.setAiConfidence(1.0);
            }
            default -> throw ApiException.badRequest("Decision must be ACCEPT, CORRECT or REJECT.");
        }

        inspection.setStatus(InspectionStatus.REVIEWED);
        inspection.setRequiresReview(false);
        inspection.setReviewedBy(reviewer);
        inspection.setReviewedAt(Instant.now());
        inspection.setReviewNotes(request.notes());
        inspectionRepository.save(inspection);
        InspectionDetail after = detailOf(inspection);
        auditService.record("INSPECTION_REVIEWED", "Inspection", inspection.getId().toString(), before, after,
                httpRequest);
        return after;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> patterns(UUID waferId) {
        Wafer wafer = waferRepository.findById(waferId).orElseThrow(() -> ApiException.notFound("Wafer"));
        List<Defect> defects = defectRepository.findByWaferId(waferId);
        List<Map<String, Object>> payload = defects.stream().map(d -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("defectType", d.getDefectType());
            item.put("x", d.getCoordinateX());
            item.put("y", d.getCoordinateY());
            item.put("sizeMicrons", d.getSizeMicrons());
            item.put("severity", d.getSeverity().name());
            item.put("confidence", d.getConfidence());
            return item;
        }).toList();
        try {
            return aiClient.analyzePatterns(payload, wafer.getWaferCode());
        } catch (AiUnavailableException e) {
            throw ApiException.upstream(e.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public StoredResource image(UUID imageId) {
        DefectImage image = imageRepository.findById(imageId).orElseThrow(() -> ApiException.notFound("Image"));
        Resource resource = storage.load(image.getStorageKey());
        return new StoredResource(resource, image.getContentType(), image.getOriginalFilename());
    }

    public Inspection requireInspection(UUID id) {
        return inspectionRepository.findById(id).orElseThrow(() -> ApiException.notFound("Inspection"));
    }

    private void analyze(Inspection inspection, DefectImage image, byte[] bytes) {
        if (!aiClient.enabled()) {
            markAiUnavailable(inspection, "AI integration is disabled. The inspection requires human review.");
            return;
        }
        try {
            Classification result = aiClient.classify(bytes, image.getOriginalFilename(), image.getContentType(),
                    inspection.getWafer().getWaferCode());
            inspection.setModelVersion(result.modelVersion());
            inspection.setAiConfidence(result.confidence());
            inspection.setPredictedClass(result.predictedClass());
            boolean needsReview = result.requiresReview() || result.uncertain() || result.confidence() < 0.7;
            inspection.setRequiresReview(needsReview);
            inspection.setStatus(needsReview ? InspectionStatus.NEEDS_REVIEW : InspectionStatus.AI_COMPLETE);
            List<LocalizedDefect> localized = result.localization() == null ? List.of() : result.localization();
            int count = 0;
            for (LocalizedDefect item : localized.stream().limit(200).toList()) {
                Defect defect = new Defect();
                defect.setInspection(inspection);
                defect.setWafer(inspection.getWafer());
                defect.setDefectType(item.label() == null ? result.predictedClass() : item.label());
                defect.setCoordinateX(clamp(item.x()));
                defect.setCoordinateY(clamp(item.y()));
                defect.setSizeMicrons(Math.max(0, item.sizeMicrons()));
                defect.setSeverity(parseSeverity(item.severity(), result.severity()));
                defect.setConfidence(clamp(item.confidence()));
                defect.setStatus(DefectStatus.OPEN);
                defect.setSource("AI");
                defect.setSynthetic(false);
                defectRepository.save(defect);
                count++;
            }
            inspection.setDefectCount(count);
            inspection.setSummary("AI " + result.modelVersion() + " classified the image as "
                    + result.predictedClass() + " with " + String.format(Locale.ROOT, "%.1f", result.confidence() * 100)
                    + "% confidence; " + count + " localized pattern(s). "
                    + (needsReview ? "Human review is required before disposition." : "Result is advisory."));
            if (result.disclaimer() != null) {
                inspection.setReviewNotes(result.disclaimer());
            }
        } catch (AiUnavailableException e) {
            markAiUnavailable(inspection, "AI service unavailable. The image is stored and requires human review.");
        }
    }

    private void markAiUnavailable(Inspection inspection, String message) {
        inspection.setStatus(InspectionStatus.AI_UNAVAILABLE);
        inspection.setRequiresReview(true);
        inspection.setSummary(message);
        inspection.setDefectCount(0);
    }

    private InspectionDetail detailOf(Inspection inspection) {
        List<Defect> defects = defectRepository.findByInspectionId(inspection.getId());
        DefectImage image = imageRepository.findByInspectionId(inspection.getId()).stream().findFirst().orElse(null);
        List<DefectView> views = defects.stream().map(mapper::defect).toList();
        return new InspectionDetail(mapper.inspection(inspection, image), views);
    }

    private InspectionView view(Inspection inspection) {
        DefectImage image = imageRepository.findByInspectionId(inspection.getId()).stream().findFirst().orElse(null);
        return mapper.inspection(inspection, image);
    }

    private DefectSeverity parseSeverity(String primary, String fallback) {
        try {
            if (primary != null) {
                return DefectSeverity.valueOf(primary.toUpperCase(Locale.ROOT));
            }
        } catch (IllegalArgumentException ignored) {
            // fall through
        }
        try {
            if (fallback != null) {
                return DefectSeverity.valueOf(fallback.toUpperCase(Locale.ROOT));
            }
        } catch (IllegalArgumentException ignored) {
            // fall through
        }
        return DefectSeverity.MEDIUM;
    }

    private double clamp(double value) {
        return Math.max(0, Math.min(1, value));
    }

    public record StoredResource(Resource resource, String contentType, String filename) {
    }
}
