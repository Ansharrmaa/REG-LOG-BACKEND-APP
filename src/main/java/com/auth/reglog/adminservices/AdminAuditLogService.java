package com.auth.reglog.adminservices;

import com.auth.reglog.entity.AdminAuditLog;
import com.auth.reglog.repository.AdminAuditLogRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AdminAuditLogService {

    private final AdminAuditLogRepository auditLogRepository;

    public AdminAuditLogService(AdminAuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    public String currentActorUsername() {
        Authentication auth = SecurityContextHolder.getContext() != null
                ? SecurityContextHolder.getContext().getAuthentication()
                : null;
        if (auth != null && auth.getName() != null && !auth.getName().isBlank()) {
            return auth.getName();
        }
        return "admin";
    }

    @Transactional
    public void record(String action, String targetType, String targetId, String details) {
        String safeDetails = details != null && details.length() > 490 ? details.substring(0, 490) : details;
        auditLogRepository.save(new AdminAuditLog(
                currentActorUsername(),
                action,
                targetType,
                targetId,
                safeDetails != null ? safeDetails : action
        ));
    }

    @Transactional(readOnly = true)
    public List<AdminAuditLog> getRecentLogs(int limit) {
        int safeLimit = Math.min(Math.max(limit, 1), 200);
        return auditLogRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(0, safeLimit));
    }
}
