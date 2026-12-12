package com.wafermind.web;

import com.wafermind.service.QualityService;
import com.wafermind.service.WaferService;
import com.wafermind.web.Dtos.CreateLotRequest;
import com.wafermind.web.Dtos.LotView;
import com.wafermind.web.Dtos.UpdateLotRequest;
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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/lots")
public class LotController {
    private final WaferService waferService;
    private final QualityService qualityService;

    public LotController(WaferService waferService, QualityService qualityService) {
        this.waferService = waferService;
        this.qualityService = qualityService;
    }

    @GetMapping
    public List<LotView> list() {
        return waferService.listLots();
    }

    @GetMapping("/{id}")
    public LotView get(@PathVariable UUID id) {
        return waferService.getLot(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('OPERATOR','PROCESS_ENGINEER','ADMIN')")
    public LotView create(@Valid @RequestBody CreateLotRequest request, HttpServletRequest httpRequest) {
        return waferService.createLot(request, httpRequest);
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasAnyRole('OPERATOR','PROCESS_ENGINEER','ADMIN')")
    public LotView update(@PathVariable UUID id, @Valid @RequestBody UpdateLotRequest request,
                          HttpServletRequest httpRequest) {
        return waferService.updateLot(id, request, httpRequest);
    }

    @GetMapping("/{id}/quality-report")
    public Map<String, Object> qualityReport(@PathVariable UUID id) {
        return qualityService.lotQualityReport(id);
    }
}
