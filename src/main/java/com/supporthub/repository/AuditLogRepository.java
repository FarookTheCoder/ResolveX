
package com.supporthub.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.supporthub.entity.AuditLog;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    List<AuditLog> findAllByOrderByCreatedAtDesc();

    List<AuditLog> findByUserIdOrderByCreatedAtDesc(Long userId);

    List<AuditLog> findByEntityTypeAndEntityIdOrderByCreatedAtDesc(
            String entityType, Long entityId);

    @Query(
        value = """
                SELECT a FROM AuditLog a
                WHERE (:userName IS NULL OR LOWER(a.userName)
                       LIKE LOWER(CONCAT('%', :userName, '%')))
                AND (:userRole IS NULL OR a.userRole = :userRole)
                AND (:action IS NULL OR a.action = :action)
                AND (:startDate IS NULL OR a.createdAt >= :startDate)
                AND (:endDate IS NULL OR a.createdAt <= :endDate)
                ORDER BY a.createdAt DESC
                """,
        countQuery = """
                SELECT COUNT(a) FROM AuditLog a
                WHERE (:userName IS NULL OR LOWER(a.userName)
                       LIKE LOWER(CONCAT('%', :userName, '%')))
                AND (:userRole IS NULL OR a.userRole = :userRole)
                AND (:action IS NULL OR a.action = :action)
                AND (:startDate IS NULL OR a.createdAt >= :startDate)
                AND (:endDate IS NULL OR a.createdAt <= :endDate)
                """
    )
    Page<AuditLog> findFilteredLogs(
            @Param("userName") String userName,
            @Param("userRole") String userRole,
            @Param("action") String action,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            Pageable pageable
    );
}
