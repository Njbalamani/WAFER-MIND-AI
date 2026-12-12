package com.wafermind.service;

import com.wafermind.domain.AuditLog;
import com.wafermind.repo.AuditLogRepository;
import com.wafermind.security.AuthPrincipal;
import com.wafermind.util.Json;
import com.wafermind.web.Dtos.AuditView;
import com.wafermind.web.RequestContext;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class AuditService {
    private final AuditLogRepository auditLogRepository;
    private final Json json;

    public AuditService(AuditLogRepository auditLogRepository, Json json) {
        this.auditLogRepository = auditLogRepository;
        this.json = json;
    }

    @Transactional
    public void record(String action, String entityType, String entityId, Object before, Object after,
                       HttpServletRequest request) {
        AuthPrincipal principal = RequestContext.principal();
        AuditLog log = new AuditLog();
        log.setActorId(principal == null ? null : principal.id());
        log.setActorUsername(principal == null ? "system" : principal.username());
        log.setAction(action);
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setBeforeState(safe(before));
        log.setAfterState(safe(after));
        if (request != null) {
            log.setIpAddress(RequestContext.ip(request));
            log.setUserAgent(RequestContext.userAgent(request));
        } else {
            log.setIpAddress("internal");
            log.setUserAgent("system");
        }
        auditLogRepository.save(log);
    }

    @Transactional
    public void recordSystem(String action, String entityType, String entityId, Object after) {
        AuditLog log = new AuditLog();
        log.setActorUsername("system");
        log.setAction(action);
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setAfterState(safe(after));
        log.setIpAddress("internal");
        log.setUserAgent("scheduled-job");
        auditLogRepository.save(log);
    }

    @Transactional(readOnly = true)
    public Page<AuditView> search(String entityType, int page, int size) {
        Page<AuditLog> logs = entityType == null || entityType.isBlank()
                ? auditLogRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(page, size))
                : auditLogRepository.findByEntityTypeOrderByCreatedAtDesc(entityType, PageRequest.of(page, size));
        return logs.map(this::view);
    }

    @Transactional(readOnly = true)
    public List<AuditView> forEntity(String entityType, String entityId) {
        return auditLogRepository.findByEntityTypeAndEntityIdOrderByCreatedAtDesc(entityType, entityId)
                .stream().map(this::view).toList();
    }

    public AuditView view(AuditLog log) {
        return new AuditView(log.getId(), log.getActorUsername(), log.getAction(), log.getEntityType(),
                log.getEntityId(), log.getBeforeState(), log.getAfterState(), log.getIpAddress(),
                log.getUserAgent(), log.getCreatedAt());
    }

    private String safe(Object value) {
        if (value == null) {
            return null;
        }
        String text;
        if (value instanceof String s) {
            text = s;
        } else {
            text = json.write(value);
        }
        return text.length() > 12_000 ? text.substring(0, 12_000) + "..." : text;
    }

    public String entityId(UUID id) {
        return id == null ? null : id.toString();
    }
}
