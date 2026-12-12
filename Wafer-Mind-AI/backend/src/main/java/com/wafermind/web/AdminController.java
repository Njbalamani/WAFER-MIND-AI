package com.wafermind.web;

import com.wafermind.service.AuthService;
import com.wafermind.web.Dtos.UserCreateRequest;
import com.wafermind.web.Dtos.UserUpdateRequest;
import com.wafermind.web.Dtos.UserView;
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
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/users")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {
    private final AuthService authService;

    public AdminController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping
    public List<UserView> list() {
        return authService.listUsers();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserView create(@Valid @RequestBody UserCreateRequest request, HttpServletRequest httpRequest) {
        return authService.createUser(request, httpRequest);
    }

    @PatchMapping("/{id}")
    public UserView update(@PathVariable UUID id, @RequestBody UserUpdateRequest request,
                           HttpServletRequest httpRequest) {
        return authService.updateUser(id, request, httpRequest);
    }
}
