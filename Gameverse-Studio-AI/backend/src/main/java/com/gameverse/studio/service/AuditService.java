package com.gameverse.studio.service;

import com.gameverse.studio.domain.AuditLog;
import com.gameverse.studio.repository.AuditLogRepository;
import com.gameverse.studio.security.CurrentUserService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Service
public class AuditService {

    private final AuditLogRepository auditLogRepository;
    private final CurrentUserService currentUserService;

    public AuditService(AuditLogRepository auditLogRepository, CurrentUserService currentUserService) {
        this.auditLogRepository = auditLogRepository;
        this.currentUserService = currentUserService;
    }

    public void log(String action, String entityType, Object entityId, Long projectId, String detail) {
        AuditLog log = new AuditLog();
        log.setActor(currentUserService.username());
        log.setAction(action);
        log.setEntityType(entityType);
        log.setEntityId(entityId == null ? null : String.valueOf(entityId));
        log.setProjectId(projectId);
        log.setDetail(detail);
        log.setIp(clientIp());
        auditLogRepository.save(log);
    }

    public void logAs(String actor, String action, String entityType, Object entityId, Long projectId, String detail) {
        AuditLog log = new AuditLog();
        log.setActor(actor == null || actor.isBlank() ? "system" : actor);
        log.setAction(action);
        log.setEntityType(entityType);
        log.setEntityId(entityId == null ? null : String.valueOf(entityId));
        log.setProjectId(projectId);
        log.setDetail(detail);
        log.setIp(clientIp());
        auditLogRepository.save(log);
    }

    private String clientIp() {
        var attrs = RequestContextHolder.getRequestAttributes();
        if (attrs instanceof ServletRequestAttributes servletAttrs) {
            HttpServletRequest request = servletAttrs.getRequest();
            String forwarded = request.getHeader("X-Forwarded-For");
            if (forwarded != null && !forwarded.isBlank()) {
                return forwarded.split(",")[0].trim();
            }
            return request.getRemoteAddr();
        }
        return null;
    }
}
