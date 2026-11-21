
package com.supporthub.service.impl;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.supporthub.entity.AuditLog;
import com.supporthub.repository.AuditLogRepository;
import com.supporthub.service.AuditLogService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class AuditLogServiceImpl implements AuditLogService {

    private final AuditLogRepository auditLogRepository;

    @Override
    public AuditLog saveLog(AuditLog auditLog) {
        return auditLogRepository.save(auditLog);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AuditLog> getAllLogs(Pageable pageable) {
        return auditLogRepository.findAll(
                pageable
        );
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AuditLog> getFilteredLogs(
            String userName,
            String userRole,
            String action,
            LocalDateTime startDate,
            LocalDateTime endDate,
            Pageable pageable) {

        return auditLogRepository.findFilteredLogs(
                userName,
                userRole,
                action,
                startDate,
                endDate,
                pageable
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<AuditLog> getLogsByUser(Long userId) {
        return auditLogRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AuditLog> getLogsByEntity(
            String entityType, Long entityId) {

        return auditLogRepository
                .findByEntityTypeAndEntityIdOrderByCreatedAtDesc(
                        entityType, entityId);
    }
}
