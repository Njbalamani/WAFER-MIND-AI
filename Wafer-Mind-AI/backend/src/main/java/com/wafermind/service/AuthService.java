package com.wafermind.service;

import com.wafermind.domain.AppUser;
import com.wafermind.domain.DomainEnums.Role;
import com.wafermind.repo.AppUserRepository;
import com.wafermind.security.JwtService;
import com.wafermind.web.ApiException;
import com.wafermind.web.Dtos.LoginResponse;
import com.wafermind.web.Dtos.UserCreateRequest;
import com.wafermind.web.Dtos.UserUpdateRequest;
import com.wafermind.web.Dtos.UserView;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class AuthService {
    private final AppUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuditService auditService;

    public AuthService(AppUserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService,
                       AuditService auditService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.auditService = auditService;
    }

    @Transactional
    public LoginResponse login(String username, String password, HttpServletRequest request) {
        AppUser user = userRepository.findByUsername(username.trim()).orElse(null);
        if (user == null || !user.isEnabled() || !passwordEncoder.matches(password, user.getPasswordHash())) {
            auditService.record("LOGIN_FAILED", "AppUser", username, null, "invalid credentials", request);
            throw new ApiException(HttpStatus.UNAUTHORIZED, "invalid_credentials", "Invalid username or password.");
        }
        user.setLastLoginAt(Instant.now());
        userRepository.save(user);
        auditService.record("LOGIN_SUCCESS", "AppUser", user.getId().toString(), null, "session issued", request);
        String token = jwtService.issue(user);
        return new LoginResponse(token, "Bearer", jwtService.expirationSeconds(), view(user));
    }

    @Transactional(readOnly = true)
    public UserView me(UUID userId) {
        return userRepository.findById(userId).map(this::view)
                .orElseThrow(() -> ApiException.notFound("User"));
    }

    @Transactional(readOnly = true)
    public List<UserView> listUsers() {
        return userRepository.findAll().stream()
                .sorted((a, b) -> a.getUsername().compareToIgnoreCase(b.getUsername()))
                .map(this::view).toList();
    }

    @Transactional
    public UserView createUser(UserCreateRequest request, HttpServletRequest httpRequest) {
        if (userRepository.existsByUsername(request.username().trim())) {
            throw ApiException.conflict("A user with that username already exists.");
        }
        AppUser user = new AppUser();
        user.setUsername(request.username().trim());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setDisplayName(request.displayName());
        user.setEmail(request.email());
        user.setRole(request.role());
        user.setEnabled(true);
        user.setSynthetic(false);
        userRepository.save(user);
        auditService.record("USER_CREATED", "AppUser", user.getId().toString(), null, view(user), httpRequest);
        return view(user);
    }

    @Transactional
    public UserView updateUser(UUID id, UserUpdateRequest request, HttpServletRequest httpRequest) {
        AppUser user = userRepository.findById(id).orElseThrow(() -> ApiException.notFound("User"));
        UserView before = view(user);
        if (request.displayName() != null && !request.displayName().isBlank()) {
            user.setDisplayName(request.displayName());
        }
        if (request.email() != null) {
            user.setEmail(request.email());
        }
        if (request.role() != null) {
            user.setRole(request.role());
        }
        if (request.enabled() != null) {
            user.setEnabled(request.enabled());
        }
        userRepository.save(user);
        UserView after = view(user);
        auditService.record("USER_UPDATED", "AppUser", user.getId().toString(), before, after, httpRequest);
        return after;
    }

    @Transactional
    public AppUser createSeedUser(String username, String password, String displayName, Role role, boolean synthetic) {
        AppUser user = userRepository.findByUsername(username).orElseGet(AppUser::new);
        user.setUsername(username);
        if (user.getId() == null) {
            user.setPasswordHash(passwordEncoder.encode(password));
        }
        user.setDisplayName(displayName);
        user.setRole(role);
        user.setEnabled(true);
        user.setSynthetic(synthetic);
        user.setEmail(username + "@demo.wafermind.local");
        return userRepository.save(user);
    }

    public UserView view(AppUser user) {
        return new UserView(user.getId(), user.getUsername(), user.getDisplayName(), user.getEmail(), user.getRole(),
                user.isEnabled(), user.isSynthetic(), user.getLastLoginAt(), user.getCreatedAt());
    }
}
