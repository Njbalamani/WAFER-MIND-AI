package com.wafermind.service;

import com.wafermind.domain.DomainEnums.ProcessRunStatus;
import com.wafermind.domain.DomainEnums.WaferStage;
import com.wafermind.domain.Equipment;
import com.wafermind.domain.ManufacturingProcess;
import com.wafermind.domain.ProcessParameter;
import com.wafermind.domain.ProcessRun;
import com.wafermind.repo.EquipmentRepository;
import com.wafermind.repo.ManufacturingProcessRepository;
import com.wafermind.repo.ProcessParameterRepository;
import com.wafermind.repo.ProcessRunRepository;
import com.wafermind.repo.ProductionBatchRepository;
import com.wafermind.repo.WaferRepository;
import com.wafermind.web.ApiException;
import com.wafermind.web.Dtos.CreateProcessRunRequest;
import com.wafermind.web.Dtos.ParameterInput;
import com.wafermind.web.Dtos.ParameterView;
import com.wafermind.web.Dtos.ProcessComparison;
import com.wafermind.web.Dtos.ProcessRunView;
import com.wafermind.web.Dtos.ProcessView;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
public class ProcessService {
    private final ManufacturingProcessRepository processRepository;
    private final ProcessRunRepository runRepository;
    private final ProcessParameterRepository parameterRepository;
    private final ProductionBatchRepository batchRepository;
    private final WaferRepository waferRepository;
    private final EquipmentRepository equipmentRepository;
    private final WaferService waferService;
    private final ViewMapper mapper;
    private final AuditService auditService;

    public ProcessService(ManufacturingProcessRepository processRepository, ProcessRunRepository runRepository,
                          ProcessParameterRepository parameterRepository, ProductionBatchRepository batchRepository,
                          WaferRepository waferRepository, EquipmentRepository equipmentRepository,
                          WaferService waferService, ViewMapper mapper, AuditService auditService) {
        this.processRepository = processRepository;
        this.runRepository = runRepository;
        this.parameterRepository = parameterRepository;
        this.batchRepository = batchRepository;
        this.waferRepository = waferRepository;
        this.equipmentRepository = equipmentRepository;
        this.waferService = waferService;
        this.mapper = mapper;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<ProcessView> listProcesses() {
        return processRepository.findAllByOrderByCodeAsc().stream().map(mapper::process).toList();
    }

    @Transactional(readOnly = true)
    public List<ProcessRunView> listRuns(UUID lotId) {
        List<ProcessRun> runs = lotId == null
                ? runRepository.findAllByOrderByStartedAtDesc()
                : runRepository.findByLotIdOrderByStartedAtDesc(lotId);
        return runs.stream().map(this::runView).toList();
    }

    @Transactional(readOnly = true)
    public ProcessRunView getRun(UUID id) {
        return runView(requireRun(id));
    }

    @Transactional
    public ProcessRunView createRun(CreateProcessRunRequest request, HttpServletRequest httpRequest) {
        ManufacturingProcess process = processRepository.findById(request.processId())
                .orElseThrow(() -> ApiException.notFound("Process"));
        ProcessRun run = new ProcessRun();
        run.setRunCode("RUN-" + System.currentTimeMillis());
        run.setProcess(process);
        run.setLot(waferService.requireLot(request.lotId()));
        if (request.batchId() != null) {
            run.setBatch(batchRepository.findById(request.batchId())
                    .orElseThrow(() -> ApiException.notFound("Batch")));
        }
        if (request.waferId() != null) {
            run.setWafer(waferRepository.findById(request.waferId())
                    .orElseThrow(() -> ApiException.notFound("Wafer")));
        }
        if (request.equipmentId() != null) {
            Equipment equipment = equipmentRepository.findById(request.equipmentId())
                    .orElseThrow(() -> ApiException.notFound("Equipment"));
            run.setEquipment(equipment);
        }
        run.setStage(stageFor(process));
        run.setStatus(ProcessRunStatus.RUNNING);
        run.setStartedAt(Instant.now());
        run.setNotes(request.notes());
        run.setSynthetic(false);
        runRepository.save(run);

        List<ProcessParameter> parameters = new ArrayList<>();
        if (request.parameters() != null) {
            for (ParameterInput input : request.parameters()) {
                ProcessParameter parameter = buildParameter(run, input);
                parameters.add(parameterRepository.save(parameter));
            }
        }
        ProcessRunView view = mapper.run(run, parameters);
        auditService.record("PROCESS_RUN_STARTED", "ProcessRun", run.getId().toString(), null, view, httpRequest);
        return view;
    }

    @Transactional
    public ProcessRunView completeRun(UUID id, String notes, HttpServletRequest httpRequest) {
        ProcessRun run = requireRun(id);
        ProcessRunView before = runView(run);
        run.setStatus(ProcessRunStatus.COMPLETED);
        run.setCompletedAt(Instant.now());
        if (notes != null && !notes.isBlank()) {
            run.setNotes(notes);
        }
        runRepository.save(run);
        ProcessRunView after = runView(run);
        auditService.record("PROCESS_RUN_COMPLETED", "ProcessRun", run.getId().toString(), before, after, httpRequest);
        return after;
    }

    @Transactional(readOnly = true)
    public ProcessComparison compare(List<UUID> ids) {
        if (ids == null || ids.size() < 2) {
            throw ApiException.badRequest("Select at least two process runs to compare.");
        }
        if (ids.size() > 8) {
            throw ApiException.badRequest("A maximum of eight runs can be compared at once.");
        }
        List<ProcessRunView> runs = ids.stream().map(id -> runView(requireRun(id))).toList();
        Map<String, Object> deviations = new LinkedHashMap<>();
        for (ProcessRunView run : runs) {
            for (ParameterView parameter : run.parameters()) {
                @SuppressWarnings("unchecked")
                Map<String, Object> stat = (Map<String, Object>) deviations.computeIfAbsent(
                        parameter.name(), key -> {
                            Map<String, Object> m = new LinkedHashMap<>();
                            m.put("unit", parameter.unit());
                            m.put("values", new ArrayList<Map<String, Object>>());
                            return m;
                        });
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> values = (List<Map<String, Object>>) stat.get("values");
                Map<String, Object> entry = new LinkedHashMap<>();
                entry.put("runId", run.id());
                entry.put("runCode", run.runCode());
                entry.put("value", parameter.value());
                entry.put("withinSpec", parameter.withinSpec());
                values.add(entry);
            }
        }
        deviations.values().forEach(value -> {
            @SuppressWarnings("unchecked")
            Map<String, Object> stat = (Map<String, Object>) value;
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> values = (List<Map<String, Object>>) stat.get("values");
            double min = values.stream().mapToDouble(v -> ((Number) v.get("value")).doubleValue()).min().orElse(0);
            double max = values.stream().mapToDouble(v -> ((Number) v.get("value")).doubleValue()).max().orElse(0);
            double avg = values.stream().mapToDouble(v -> ((Number) v.get("value")).doubleValue()).average().orElse(0);
            stat.put("min", min);
            stat.put("max", max);
            stat.put("avg", avg);
            stat.put("spread", max - min);
        });
        return new ProcessComparison(runs, deviations);
    }

    public ProcessRun requireRun(UUID id) {
        return runRepository.findById(id).orElseThrow(() -> ApiException.notFound("Process run"));
    }

    public ProcessRunView runView(ProcessRun run) {
        return mapper.run(run, parameterRepository.findByProcessRunIdOrderByRecordedAtAsc(run.getId()));
    }

    public ManufacturingProcess requireProcess(UUID id) {
        return processRepository.findById(id).orElseThrow(() -> ApiException.notFound("Process"));
    }

    private ProcessParameter buildParameter(ProcessRun run, ParameterInput input) {
        ProcessParameter parameter = new ProcessParameter();
        parameter.setProcessRun(run);
        parameter.setParameterName(input.name().trim());
        parameter.setValue(input.value());
        parameter.setUnit(input.unit().trim());
        parameter.setLowerLimit(input.lowerLimit());
        parameter.setUpperLimit(input.upperLimit());
        boolean within = (input.lowerLimit() == null || input.value() >= input.lowerLimit())
                && (input.upperLimit() == null || input.value() <= input.upperLimit());
        parameter.setWithinSpec(within);
        parameter.setRecordedAt(Instant.now());
        return parameter;
    }

    private WaferStage stageFor(ManufacturingProcess process) {
        String type = process.getProcessType() == null ? "" : process.getProcessType().toUpperCase(Locale.ROOT);
        if (type.contains("LITHO")) {
            return WaferStage.LITHOGRAPHY;
        }
        if (type.contains("ETCH")) {
            return WaferStage.ETCH;
        }
        if (type.contains("DEPOSITION") || type.contains("CVD") || type.contains("PVD")) {
            return WaferStage.DEPOSITION;
        }
        if (type.contains("CMP") || type.contains("POLISH")) {
            return WaferStage.CMP;
        }
        if (type.contains("INSPECT") || type.contains("METROLOGY")) {
            return WaferStage.INSPECTION;
        }
        try {
            return WaferStage.valueOf(type);
        } catch (IllegalArgumentException e) {
            return WaferStage.RAW;
        }
    }
}
