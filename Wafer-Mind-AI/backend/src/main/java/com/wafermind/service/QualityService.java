package com.wafermind.service;

import com.wafermind.domain.AppUser;
import com.wafermind.domain.DomainEnums.IncidentStatus;
import com.wafermind.domain.QualityIncident;
import com.wafermind.repo.AppUserRepository;
import com.wafermind.repo.DefectRepository;
import com.wafermind.repo.InspectionRepository;
import com.wafermind.repo.QualityIncidentRepository;
import com.wafermind.repo.WaferRepository;
import com.wafermind.repo.YieldPredictionRepository;
import com.wafermind.security.AuthPrincipal;
import com.wafermind.web.ApiException;
import com.wafermind.web.Dtos.IncidentCreateRequest;
import com.wafermind.web.Dtos.IncidentUpdateRequest;
import com.wafermind.web.Dtos.IncidentView;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class QualityService {
    private final QualityIncidentRepository incidentRepository;
    private final AppUserRepository userRepository;
    private final WaferRepository waferRepository;
    private final InspectionRepository inspectionRepository;
    private final DefectRepository defectRepository;
    private final YieldPredictionRepository yieldRepository;
    private final WaferService waferService;
    private final ViewMapper mapper;
    private final AuditService auditService;

    public QualityService(QualityIncidentRepository incidentRepository, AppUserRepository userRepository,
                          WaferRepository waferRepository, InspectionRepository inspectionRepository,
                          DefectRepository defectRepository, YieldPredictionRepository yieldRepository,
                          WaferService waferService, ViewMapper mapper, AuditService auditService) {
        this.incidentRepository = incidentRepository;
        this.userRepository = userRepository;
        this.waferRepository = waferRepository;
        this.inspectionRepository = inspectionRepository;
        this.defectRepository = defectRepository;
        this.yieldRepository = yieldRepository;
        this.waferService = waferService;
        this.mapper = mapper;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<IncidentView> list(IncidentStatus status) {
        return (status == null ? incidentRepository.findAllByOrderByOpenedAtDesc()
                : incidentRepository.findByStatusOrderByOpenedAtDesc(status))
                .stream().map(mapper::incident).toList();
    }

    @Transactional(readOnly = true)
    public IncidentView get(UUID id) {
        return mapper.incident(require(id));
    }

    @Transactional
    public IncidentView create(IncidentCreateRequest request, AuthPrincipal principal, HttpServletRequest httpRequest) {
        QualityIncident incident = new QualityIncident();
        incident.setIncidentCode("QI-" + System.currentTimeMillis());
        incident.setTitle(request.title());
        incident.setDescription(request.description());
        incident.setSeverity(request.severity());
        incident.setStatus(IncidentStatus.OPEN);
        incident.setOpenedAt(Instant.now());
        incident.setContainment(request.containment());
        if (request.lotId() != null) {
            incident.setLot(waferService.requireLot(request.lotId()));
        }
        if (request.waferId() != null) {
            incident.setWafer(waferService.requireWafer(request.waferId()));
            if (incident.getLot() == null) {
                incident.setLot(incident.getWafer().getLot());
            }
        }
        if (request.assignedToId() != null) {
            incident.setAssignedTo(user(request.assignedToId()));
        }
        incident.setSynthetic(incident.getLot() != null && incident.getLot().isSynthetic());
        incidentRepository.save(incident);
        IncidentView view = mapper.incident(incident);
        auditService.record("INCIDENT_CREATED", "QualityIncident", incident.getId().toString(), null, view,
                httpRequest);
        return view;
    }

    @Transactional
    public IncidentView update(UUID id, IncidentUpdateRequest request, HttpServletRequest httpRequest) {
        QualityIncident incident = require(id);
        IncidentView before = mapper.incident(incident);
        if (request.status() != null) {
            incident.setStatus(request.status());
            if (request.status() == IncidentStatus.RESOLVED || request.status() == IncidentStatus.CLOSED) {
                incident.setClosedAt(Instant.now());
            }
        }
        if (request.severity() != null) {
            incident.setSeverity(request.severity());
        }
        if (request.containment() != null) {
            incident.setContainment(request.containment());
        }
        if (request.resolution() != null) {
            incident.setResolution(request.resolution());
        }
        if (request.assignedToId() != null) {
            incident.setAssignedTo(user(request.assignedToId()));
        }
        incidentRepository.save(incident);
        IncidentView after = mapper.incident(incident);
        auditService.record("INCIDENT_UPDATED", "QualityIncident", id.toString(), before, after, httpRequest);
        return after;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> lotQualityReport(UUID lotId) {
        var lot = waferService.requireLot(lotId);
        Map<String, Object> report = new LinkedHashMap<>();
        report.put("generatedAt", Instant.now());
        report.put("lot", waferService.lotView(lot));
        report.put("waferCount", waferRepository.countByLotId(lotId));
        report.put("incidents", incidentRepository.findByLotIdOrderByOpenedAtDesc(lotId)
                .stream().map(mapper::incident).toList());
        report.put("inspections", inspectionRepository.findByWafer_Lot_Id(lotId)
                .stream().map(i -> mapper.inspection(i, null)).toList());
        report.put("defects", defectRepository.findByWafer_Lot_Id(lotId)
                .stream().map(mapper::defect).toList());
        report.put("yieldPredictions", yieldRepository.findByLotIdOrderByCreatedAtDesc(lotId)
                .stream().map(mapper::yield).toList());
        report.put("synthetic", lot.isSynthetic());
        report.put("disclaimer", lot.isSynthetic()
                ? "This report includes synthetic demonstration records. It is not a production quality record."
                : "Advisory report generated by WaferMind AI. Confirm against the controlled quality system.");
        return report;
    }

    private QualityIncident require(UUID id) {
        return incidentRepository.findById(id).orElseThrow(() -> ApiException.notFound("Quality incident"));
    }

    private AppUser user(UUID id) {
        return userRepository.findById(id).orElseThrow(() -> ApiException.notFound("User"));
    }
}
