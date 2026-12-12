package com.wafermind.security;

import com.wafermind.domain.DomainEnums.Role;

import java.util.UUID;

public record AuthPrincipal(UUID id, String username, String displayName, Role role) {
}
