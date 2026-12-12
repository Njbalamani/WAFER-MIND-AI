package com.wafermind.web;

import com.wafermind.security.AuthPrincipal;
import com.wafermind.service.YieldService;
import com.wafermind.web.Dtos.YieldAnalytics;
import com.wafermind.web.Dtos.YieldPredictionView;
import com.wafermind.web.Dtos.YieldRequest;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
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
@RequestMapping("/api/yield")
public class YieldController {
    private final YieldService yieldService;

    public YieldController(YieldService yieldService) {
        this.yieldService = yieldService;
    }

    @PostMapping("/predict")
    @ResponseStatus(HttpStatus.CREATED)
    public YieldPredictionView predict(@Valid @RequestBody YieldRequest request,
                                       @AuthenticationPrincipal AuthPrincipal principal,
                                       HttpServletRequest httpRequest) {
        return yieldService.predict(request, principal, httpRequest);
    }

    @GetMapping("/predictions")
    public List<YieldPredictionView> predictions(@RequestParam(required = false) UUID lotId) {
        return yieldService.list(lotId);
    }

    @GetMapping("/predictions/{id}")
    public YieldPredictionView prediction(@PathVariable UUID id) {
        return yieldService.get(id);
    }

    @GetMapping("/analytics")
    public YieldAnalytics analytics() {
        return yieldService.analytics();
    }
}
