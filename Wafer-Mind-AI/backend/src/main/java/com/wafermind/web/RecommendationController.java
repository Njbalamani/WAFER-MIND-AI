package com.wafermind.web;

import com.wafermind.domain.DomainEnums.RecommendationStatus;
import com.wafermind.security.AuthPrincipal;
import com.wafermind.service.RecommendationService;
import com.wafermind.web.Dtos.RecommendationDecisionRequest;
import com.wafermind.web.Dtos.RecommendationGenerateRequest;
import com.wafermind.web.Dtos.RecommendationView;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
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
@RequestMapping("/api/recommendations")
public class RecommendationController {
    private final RecommendationService recommendationService;

    public RecommendationController(RecommendationService recommendationService) {
        this.recommendationService = recommendationService;
    }

    @GetMapping
    public List<RecommendationView> list(@RequestParam(required = false) RecommendationStatus status) {
        return recommendationService.list(status);
    }

    @GetMapping("/{id}")
    public RecommendationView get(@PathVariable UUID id) {
        return recommendationService.get(id);
    }

    @PostMapping("/generate")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('PROCESS_ENGINEER','ADMIN')")
    public List<RecommendationView> generate(@Valid @RequestBody RecommendationGenerateRequest request,
                                             @AuthenticationPrincipal AuthPrincipal principal,
                                             HttpServletRequest httpRequest) {
        return recommendationService.generate(request, principal, httpRequest);
    }

    @PostMapping("/{id}/submit")
    @PreAuthorize("hasAnyRole('PROCESS_ENGINEER','ADMIN')")
    public RecommendationView submit(@PathVariable UUID id, HttpServletRequest httpRequest) {
        return recommendationService.submit(id, httpRequest);
    }

    @PostMapping("/{id}/decision")
    @PreAuthorize("hasAnyRole('PROCESS_ENGINEER','ADMIN')")
    public RecommendationView decide(@PathVariable UUID id,
                                     @Valid @RequestBody RecommendationDecisionRequest request,
                                     @AuthenticationPrincipal AuthPrincipal principal,
                                     HttpServletRequest httpRequest) {
        return recommendationService.decide(id, request, principal, httpRequest);
    }
}
