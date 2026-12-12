package com.wafermind.web;

import com.wafermind.service.ProcessService;
import com.wafermind.web.Dtos.CreateProcessRunRequest;
import com.wafermind.web.Dtos.ProcessComparison;
import com.wafermind.web.Dtos.ProcessRunView;
import com.wafermind.web.Dtos.ProcessView;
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
public class ProcessController {
    private final ProcessService processService;

    public ProcessController(ProcessService processService) {
        this.processService = processService;
    }

    @GetMapping("/processes")
    public List<ProcessView> processes() {
        return processService.listProcesses();
    }

    @GetMapping("/process-runs")
    public List<ProcessRunView> runs(@RequestParam(required = false) UUID lotId) {
        return processService.listRuns(lotId);
    }

    @GetMapping("/process-runs/compare")
    public ProcessComparison compare(@RequestParam List<UUID> ids) {
        return processService.compare(ids);
    }

    @GetMapping("/process-runs/{id}")
    public ProcessRunView run(@PathVariable UUID id) {
        return processService.getRun(id);
    }

    @PostMapping("/process-runs")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('OPERATOR','PROCESS_ENGINEER','ADMIN')")
    public ProcessRunView create(@Valid @RequestBody CreateProcessRunRequest request,
                                 HttpServletRequest httpRequest) {
        return processService.createRun(request, httpRequest);
    }

    @PatchMapping("/process-runs/{id}/complete")
    @PreAuthorize("hasAnyRole('OPERATOR','PROCESS_ENGINEER','ADMIN')")
    public ProcessRunView complete(@PathVariable UUID id, @RequestBody(required = false) Map<String, String> body,
                                   HttpServletRequest httpRequest) {
        String notes = body == null ? null : body.get("notes");
        return processService.completeRun(id, notes, httpRequest);
    }
}
