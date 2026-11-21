
package com.supporthub.service;

import java.time.LocalDateTime;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.supporthub.entity.AuditLog;

public interface AuditLogService {

    AuditLog saveLog(AuditLog auditLog);

    Page<AuditLog> getAllLogs(Pageable pageable);

    Page<AuditLog> getFilteredLogs(
            String userName,
            String userRole,
            String action,
            LocalDateTime startDate,
            LocalDateTime endDate,
            Pageable pageable
    );

    java.util.List<AuditLog> getLogsByUser(Long userId);

    java.util.List<AuditLog> getLogsByEntity(String entityType, Long entityId);
}
