package com.wafermind.web;

import com.wafermind.domain.DomainEnums.IncidentStatus;
import com.wafermind.security.AuthPrincipal;
import com.wafermind.service.QualityService;
import com.wafermind.web.Dtos.IncidentCreateRequest;
import com.wafermind.web.Dtos.IncidentUpdateRequest;
import com.wafermind.web.Dtos.IncidentView;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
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
@RequestMapping("/api/incidents")
public class QualityController {
    private final QualityService qualityService;

    public QualityController(QualityService qualityService) {
        this.qualityService = qualityService;
    }

    @GetMapping
    public List<IncidentView> list(@RequestParam(required = false) IncidentStatus status) {
        return qualityService.list(status);
    }

    @GetMapping("/{id}")
    public IncidentView get(@PathVariable UUID id) {
        return qualityService.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('QUALITY_ENGINEER','OPERATOR','ADMIN')")
    public IncidentView create(@Valid @RequestBody IncidentCreateRequest request,
                               @AuthenticationPrincipal AuthPrincipal principal,
                               HttpServletRequest httpRequest) {
        return qualityService.create(request, principal, httpRequest);
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasAnyRole('QUALITY_ENGINEER','ADMIN')")
    public IncidentView update(@PathVariable UUID id, @Valid @RequestBody IncidentUpdateRequest request,
                               HttpServletRequest httpRequest) {
        return qualityService.update(id, request, httpRequest);
    }
}
