package com.wafermind.web;

import com.wafermind.service.EquipmentService;
import com.wafermind.web.Dtos.EquipmentDetail;
import com.wafermind.web.Dtos.EquipmentRiskView;
import com.wafermind.web.Dtos.EquipmentView;
import com.wafermind.web.Dtos.MaintenanceCreateRequest;
import com.wafermind.web.Dtos.MaintenanceView;
import com.wafermind.web.Dtos.TelemetryBatchRequest;
import com.wafermind.web.Dtos.TelemetryView;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class EquipmentController {
    private final EquipmentService equipmentService;

    public EquipmentController(EquipmentService equipmentService) {
        this.equipmentService = equipmentService;
    }

    @GetMapping("/equipment")
    public List<EquipmentView> list() {
        return equipmentService.list();
    }

    @GetMapping("/equipment/{id}")
    public EquipmentDetail detail(@PathVariable UUID id) {
        return equipmentService.detail(id);
    }

    @GetMapping("/equipment/{id}/telemetry")
    public List<TelemetryView> telemetry(@PathVariable UUID id,
                                         @RequestParam(defaultValue = "24") int hours) {
        return equipmentService.telemetry(id, hours);
    }

    @PostMapping("/equipment/{id}/telemetry")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @PreAuthorize("hasAnyRole('MAINTENANCE_ENGINEER','PROCESS_ENGINEER','ADMIN')")
    public List<TelemetryView> ingest(@PathVariable UUID id, @Valid @RequestBody TelemetryBatchRequest request,
                                      HttpServletRequest httpRequest) {
        return equipmentService.ingest(id, request, httpRequest);
    }

    @PostMapping("/equipment/{id}/assess-risk")
    @PreAuthorize("hasAnyRole('MAINTENANCE_ENGINEER','PROCESS_ENGINEER','ADMIN')")
    public EquipmentRiskView assessRisk(@PathVariable UUID id, HttpServletRequest httpRequest) {
        return equipmentService.assessRisk(id, httpRequest);
    }

    @GetMapping("/equipment/{id}/anomalies")
    public Map<String, Object> anomalies(@PathVariable UUID id, @RequestParam(defaultValue = "24") int hours) {
        return equipmentService.anomalies(id, hours);
    }

    @PostMapping("/equipment/{id}/maintenance")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('MAINTENANCE_ENGINEER','ADMIN')")
    public MaintenanceView createMaintenance(@PathVariable UUID id,
                                             @Valid @RequestBody MaintenanceCreateRequest request,
                                             HttpServletRequest httpRequest) {
        return equipmentService.createMaintenance(id, request, httpRequest);
    }

    @GetMapping("/maintenance")
    public List<MaintenanceView> maintenance() {
        return equipmentService.maintenanceList();
    }

    @PatchMapping("/maintenance/{id}")
    @PreAuthorize("hasAnyRole('MAINTENANCE_ENGINEER','ADMIN')")
    public MaintenanceView updateMaintenance(@PathVariable UUID id,
                                             @Valid @RequestBody MaintenanceCreateRequest request,
                                             HttpServletRequest httpRequest) {
        return equipmentService.updateMaintenance(id, request, httpRequest);
    }
}
