package com.wafermind.web;

import com.wafermind.security.AuthPrincipal;
import com.wafermind.service.AuditService;
import com.wafermind.service.AuthService;
import com.wafermind.web.Dtos.LoginRequest;
import com.wafermind.web.Dtos.LoginResponse;
import com.wafermind.web.Dtos.UserView;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService authService;
    private final AuditService auditService;

    public AuthController(AuthService authService, AuditService auditService) {
        this.authService = authService;
        this.auditService = auditService;
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request, HttpServletRequest httpRequest) {
        return authService.login(request.username(), request.password(), httpRequest);
    }

    @GetMapping("/me")
    public UserView me(@org.springframework.security.core.annotation.AuthenticationPrincipal AuthPrincipal principal) {
        return authService.me(principal.id());
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@org.springframework.security.core.annotation.AuthenticationPrincipal AuthPrincipal principal,
                       HttpServletRequest request) {
        auditService.record("LOGOUT", "AppUser", principal.id().toString(), null,
                Map.of("event", "client logout"), request);
    }
}
