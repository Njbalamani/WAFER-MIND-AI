package com.wafermind.web;

import com.wafermind.service.WaferService;
import com.wafermind.web.Dtos.PageResponse;
import com.wafermind.web.Dtos.TraceabilityView;
import com.wafermind.web.Dtos.WaferDetail;
import com.wafermind.web.Dtos.WaferView;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/wafers")
public class WaferController {
    private final WaferService waferService;

    public WaferController(WaferService waferService) {
        this.waferService = waferService;
    }

    @GetMapping
    public PageResponse<WaferView> list(@RequestParam(required = false) UUID lotId,
                                        @RequestParam(defaultValue = "0") int page,
                                        @RequestParam(defaultValue = "25") int size) {
        return waferService.listWafers(lotId, page, size);
    }

    @GetMapping("/{id}")
    public WaferDetail detail(@PathVariable UUID id) {
        return waferService.getWaferDetail(id);
    }

    @GetMapping("/{id}/traceability")
    public TraceabilityView traceability(@PathVariable UUID id) {
        return waferService.traceability(id);
    }
}
