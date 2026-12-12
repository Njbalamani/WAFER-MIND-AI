package com.wafermind.web;

import com.wafermind.service.WaferService;
import com.wafermind.web.Dtos.BatchView;
import com.wafermind.web.Dtos.CreateBatchRequest;
import com.wafermind.web.Dtos.UpdateBatchRequest;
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
import java.util.UUID;

@RestController
@RequestMapping("/api/batches")
public class BatchController {
    private final WaferService waferService;

    public BatchController(WaferService waferService) {
        this.waferService = waferService;
    }

    @GetMapping
    public List<BatchView> list(@RequestParam(required = false) UUID lotId) {
        return waferService.listBatches(lotId);
    }

    @GetMapping("/{id}")
    public BatchView get(@PathVariable UUID id) {
        return waferService.getBatch(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('OPERATOR','PROCESS_ENGINEER','ADMIN')")
    public BatchView create(@Valid @RequestBody CreateBatchRequest request, HttpServletRequest httpRequest) {
        return waferService.createBatch(request, httpRequest);
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasAnyRole('OPERATOR','PROCESS_ENGINEER','ADMIN')")
    public BatchView update(@PathVariable UUID id, @Valid @RequestBody UpdateBatchRequest request,
                            HttpServletRequest httpRequest) {
        return waferService.updateBatch(id, request, httpRequest);
    }
}
