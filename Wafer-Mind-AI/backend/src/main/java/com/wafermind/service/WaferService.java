package com.wafermind.service;

import com.wafermind.domain.Defect;
import com.wafermind.domain.DefectImage;
import com.wafermind.domain.DomainEnums.BatchStatus;
import com.wafermind.domain.DomainEnums.DefectStatus;
import com.wafermind.domain.DomainEnums.IncidentStatus;
import com.wafermind.domain.DomainEnums.LotStatus;
import com.wafermind.domain.DomainEnums.WaferStage;
import com.wafermind.domain.DomainEnums.WaferStatus;
import com.wafermind.domain.Inspection;
import com.wafermind.domain.ProcessParameter;
import com.wafermind.domain.ProcessRun;
import com.wafermind.domain.ProductionBatch;
import com.wafermind.domain.QualityIncident;
import com.wafermind.domain.Wafer;
import com.wafermind.domain.WaferLot;
import com.wafermind.domain.YieldPrediction;
import com.wafermind.repo.DefectImageRepository;
import com.wafermind.repo.DefectRepository;
import com.wafermind.repo.InspectionRepository;
import com.wafermind.repo.ProcessParameterRepository;
import com.wafermind.repo.ProcessRunRepository;
import com.wafermind.repo.ProductionBatchRepository;
import com.wafermind.repo.QualityIncidentRepository;
import com.wafermind.repo.WaferLotRepository;
import com.wafermind.repo.WaferRepository;
import com.wafermind.repo.YieldPredictionRepository;
import com.wafermind.web.ApiException;
import com.wafermind.web.Dtos.AuditView;
import com.wafermind.web.Dtos.BatchView;
import com.wafermind.web.Dtos.CreateBatchRequest;
import com.wafermind.web.Dtos.CreateLotRequest;
import com.wafermind.web.Dtos.InspectionDetail;
import com.wafermind.web.Dtos.LotView;
import com.wafermind.web.Dtos.PageResponse;
import com.wafermind.web.Dtos.ProcessRunView;
import com.wafermind.web.Dtos.TraceabilityView;
import com.wafermind.web.Dtos.UpdateBatchRequest;
import com.wafermind.web.Dtos.UpdateLotRequest;
import com.wafermind.web.Dtos.WaferDetail;
import com.wafermind.web.Dtos.WaferView;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

@Service
public class WaferService {
    private static final EnumSet<IncidentStatus> CLOSED_INCIDENT_STATES =
            EnumSet.of(IncidentStatus.RESOLVED, IncidentStatus.CLOSED);

    private final WaferLotRepository lotRepository;
    private final WaferRepository waferRepository;
    private final ProductionBatchRepository batchRepository;
    private final InspectionRepository inspectionRepository;
    private final DefectRepository defectRepository;
    private final DefectImageRepository imageRepository;
    private final YieldPredictionRepository yieldRepository;
    private final QualityIncidentRepository incidentRepository;
    private final ProcessRunRepository runRepository;
    private final ProcessParameterRepository parameterRepository;
    private final ViewMapper mapper;
    private final AuditService auditService;

    public WaferService(WaferLotRepository lotRepository, WaferRepository waferRepository,
                        ProductionBatchRepository batchRepository, InspectionRepository inspectionRepository,
                        DefectRepository defectRepository, DefectImageRepository imageRepository,
                        YieldPredictionRepository yieldRepository, QualityIncidentRepository incidentRepository,
                        ProcessRunRepository runRepository, ProcessParameterRepository parameterRepository,
                        ViewMapper mapper, AuditService auditService) {
        this.lotRepository = lotRepository;
        this.waferRepository = waferRepository;
        this.batchRepository = batchRepository;
        this.inspectionRepository = inspectionRepository;
        this.defectRepository = defectRepository;
        this.imageRepository = imageRepository;
        this.yieldRepository = yieldRepository;
        this.incidentRepository = incidentRepository;
        this.runRepository = runRepository;
        this.parameterRepository = parameterRepository;
        this.mapper = mapper;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<LotView> listLots() {
        return lotRepository.findAllByOrderByCreatedAtDesc().stream().map(this::lotView).toList();
    }

    @Transactional(readOnly = true)
    public LotView getLot(UUID id) {
        return lotView(requireLot(id));
    }

    @Transactional
    public LotView createLot(CreateLotRequest request, HttpServletRequest httpRequest) {
        String code = request.lotCode().trim();
        if (lotRepository.existsByLotCode(code)) {
            throw ApiException.conflict("Lot code already exists.");
        }
        WaferLot lot = new WaferLot();
        lot.setLotCode(code);
        lot.setProductCode(request.productCode().trim());
        lot.setProductName(request.productName().trim());
        lot.setQuantity(request.quantity());
        lot.setStatus(LotStatus.CREATED);
        lot.setCurrentStage(WaferStage.RAW);
        lot.setSynthetic(false);
        lot.setNotes(request.notes());
        lotRepository.save(lot);

        for (int slot = 1; slot <= request.quantity(); slot++) {
            Wafer wafer = new Wafer();
            wafer.setWaferCode(code + "-W" + String.format("%02d", slot));
            wafer.setLot(lot);
            wafer.setSlotNumber(slot);
            wafer.setDiameterMm(300);
            wafer.setStatus(WaferStatus.AVAILABLE);
            wafer.setCurrentStage(WaferStage.RAW);
            wafer.setDieGridSize(25);
            wafer.setSynthetic(false);
            waferRepository.save(wafer);
        }
        LotView view = lotView(lot);
        auditService.record("LOT_CREATED", "WaferLot", lot.getId().toString(), null, view, httpRequest);
        return view;
    }

    @Transactional
    public LotView updateLot(UUID id, UpdateLotRequest request, HttpServletRequest httpRequest) {
        WaferLot lot = requireLot(id);
        LotView before = lotView(lot);
        if (request.status() != null) {
            lot.setStatus(request.status());
        }
        if (request.currentStage() != null) {
            lot.setCurrentStage(request.currentStage());
            if (request.currentStage() == WaferStage.COMPLETED) {
                lot.setStatus(LotStatus.COMPLETED);
            }
        }
        if (request.notes() != null) {
            lot.setNotes(request.notes());
        }
        lotRepository.save(lot);
        LotView after = lotView(lot);
        auditService.record("LOT_UPDATED", "WaferLot", lot.getId().toString(), before, after, httpRequest);
        return after;
    }

    @Transactional(readOnly = true)
    public PageResponse<WaferView> listWafers(UUID lotId, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100));
        Page<Wafer> wafers = lotId == null
                ? waferRepository.findAll(pageable)
                : waferRepository.findByLotId(lotId, pageable);
        List<WaferView> content = wafers.getContent().stream().map(this::waferView).toList();
        return new PageResponse<>(content, wafers.getNumber(), wafers.getSize(), wafers.getTotalElements(),
                wafers.getTotalPages());
    }

    @Transactional(readOnly = true)
    public WaferDetail getWaferDetail(UUID id) {
        Wafer wafer = requireWafer(id);
        List<Inspection> inspections = inspectionRepository.findByWaferIdOrderByCreatedAtDesc(id);
        List<Defect> defects = defectRepository.findByWaferId(id);
        List<YieldPrediction> yields = yieldRepository.findByLotIdOrderByCreatedAtDesc(wafer.getLot().getId());
        return new WaferDetail(waferView(wafer),
                lotView(wafer.getLot()),
                inspections.stream().map(i -> mapper.inspection(i, firstImage(i.getId()))).toList(),
                defects.stream().map(mapper::defect).toList(),
                yields.stream().filter(y -> y.getWafer() == null || y.getWafer().getId().equals(id))
                        .map(mapper::yield).toList());
    }

    @Transactional(readOnly = true)
    public TraceabilityView traceability(UUID waferId) {
        Wafer wafer = requireWafer(waferId);
        WaferLot lot = wafer.getLot();
        List<ProductionBatch> batches = batchRepository.findByLotIdOrderByStartedAtDesc(lot.getId());
        List<ProcessRun> runs = runRepository.findByLotIdOrderByStartedAtDesc(lot.getId());
        List<InspectionDetail> inspections = inspectionRepository.findByWaferIdOrderByCreatedAtDesc(waferId)
                .stream().map(i -> new InspectionDetail(mapper.inspection(i, firstImage(i.getId())),
                        defectRepository.findByInspectionId(i.getId()).stream().map(mapper::defect).toList()))
                .toList();
        List<YieldPrediction> yields = yieldRepository.findByLotIdOrderByCreatedAtDesc(lot.getId());
        List<QualityIncident> incidents = incidentRepository.findByWaferIdOrderByOpenedAtDesc(waferId);
        List<AuditView> audit = new java.util.ArrayList<>();
        audit.addAll(auditService.forEntity("Wafer", waferId.toString()));
        audit.addAll(auditService.forEntity("WaferLot", lot.getId().toString()));
        audit.sort(Comparator.comparing(AuditView::createdAt).reversed());

        List<ProcessRunView> runViews = runs.stream().map(run -> mapper.run(run,
                parameterRepository.findByProcessRunIdOrderByRecordedAtAsc(run.getId()))).toList();

        return new TraceabilityView(waferView(wafer), lotView(lot), batches.stream().map(mapper::batch).toList(),
                runViews, inspections, yields.stream().map(mapper::yield).toList(),
                incidents.stream().map(mapper::incident).toList(), audit);
    }

    @Transactional(readOnly = true)
    public List<BatchView> listBatches(UUID lotId) {
        List<ProductionBatch> batches = lotId == null
                ? batchRepository.findAllByOrderByCreatedAtDesc()
                : batchRepository.findByLotIdOrderByStartedAtDesc(lotId);
        return batches.stream().map(mapper::batch).toList();
    }

    @Transactional(readOnly = true)
    public BatchView getBatch(UUID id) {
        return mapper.batch(requireBatch(id));
    }

    @Transactional
    public BatchView createBatch(CreateBatchRequest request, HttpServletRequest httpRequest) {
        String code = request.batchCode().trim();
        if (batchRepository.existsByBatchCode(code)) {
            throw ApiException.conflict("Batch code already exists.");
        }
        ProductionBatch batch = new ProductionBatch();
        batch.setBatchCode(code);
        batch.setLot(requireLot(request.lotId()));
        batch.setLine(request.line().trim());
        batch.setStatus(BatchStatus.PLANNED);
        batch.setPlannedQuantity(request.plannedQuantity());
        batch.setCompletedQuantity(0);
        batch.setSynthetic(false);
        batchRepository.save(batch);
        BatchView view = mapper.batch(batch);
        auditService.record("BATCH_CREATED", "ProductionBatch", batch.getId().toString(), null, view, httpRequest);
        return view;
    }

    @Transactional
    public BatchView updateBatch(UUID id, UpdateBatchRequest request, HttpServletRequest httpRequest) {
        ProductionBatch batch = requireBatch(id);
        BatchView before = mapper.batch(batch);
        if (request.status() != null) {
            batch.setStatus(request.status());
            if (request.status() == BatchStatus.RUNNING && batch.getStartedAt() == null) {
                batch.setStartedAt(Instant.now());
            }
            if (request.status() == BatchStatus.COMPLETED) {
                batch.setEndedAt(Instant.now());
            }
        }
        if (request.completedQuantity() != null) {
            batch.setCompletedQuantity(request.completedQuantity());
        }
        batchRepository.save(batch);
        BatchView after = mapper.batch(batch);
        auditService.record("BATCH_UPDATED", "ProductionBatch", batch.getId().toString(), before, after, httpRequest);
        return after;
    }

    public WaferLot requireLot(UUID id) {
        return lotRepository.findById(id).orElseThrow(() -> ApiException.notFound("Lot"));
    }

    public Wafer requireWafer(UUID id) {
        return waferRepository.findById(id).orElseThrow(() -> ApiException.notFound("Wafer"));
    }

    public ProductionBatch requireBatch(UUID id) {
        return batchRepository.findById(id).orElseThrow(() -> ApiException.notFound("Batch"));
    }

    public LotView lotView(WaferLot lot) {
        Double latestYield = yieldRepository.findTopByLotIdOrderByCreatedAtDesc(lot.getId())
                .map(YieldPrediction::getPredictedYield).orElse(null);
        Double latestConfidence = yieldRepository.findTopByLotIdOrderByCreatedAtDesc(lot.getId())
                .map(YieldPrediction::getConfidence).orElse(null);
        long openIncidents = incidentRepository.countByLotIdAndStatusNotIn(lot.getId(), CLOSED_INCIDENT_STATES);
        return mapper.lot(lot, waferRepository.countByLotId(lot.getId()), latestYield, latestConfidence,
                openIncidents);
    }

    public WaferView waferView(Wafer wafer) {
        List<Inspection> inspections = inspectionRepository.findByWaferIdOrderByCreatedAtDesc(wafer.getId());
        Instant lastInspection = inspections.isEmpty() ? null : inspections.get(0).getCreatedAt();
        List<Defect> defects = defectRepository.findByWaferId(wafer.getId());
        long open = defects.stream().filter(d -> d.getStatus() == DefectStatus.OPEN
                || d.getStatus() == DefectStatus.CONFIRMED).count();
        return mapper.wafer(wafer, defects.size(), open, lastInspection);
    }

    private DefectImage firstImage(UUID inspectionId) {
        List<DefectImage> images = imageRepository.findByInspectionId(inspectionId);
        return images.isEmpty() ? null : images.get(0);
    }
}
