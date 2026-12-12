package com.wafermind.web;

import com.wafermind.service.AuditService;
import com.wafermind.web.Dtos.AuditView;
import com.wafermind.web.Dtos.PageResponse;
import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/audit")
public class AuditController {
    private final AuditService auditService;

    public AuditController(AuditService auditService) {
        this.auditService = auditService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','QUALITY_ENGINEER')")
    public PageResponse<AuditView> list(@RequestParam(required = false) String entityType,
                                        @RequestParam(defaultValue = "0") int page,
                                        @RequestParam(defaultValue = "50") int size) {
        Page<AuditView> result = auditService.search(entityType, Math.max(page, 0),
                Math.min(Math.max(size, 1), 200));
        return new PageResponse<>(result.getContent(), result.getNumber(), result.getSize(),
                result.getTotalElements(), result.getTotalPages());
    }
}
