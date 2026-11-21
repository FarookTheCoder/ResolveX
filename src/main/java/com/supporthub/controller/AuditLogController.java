
package com.supporthub.controller;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.supporthub.entity.AuditLog;
import com.supporthub.service.AuditLogService;

import lombok.RequiredArgsConstructor;

@Controller
@RequestMapping("/admin/audit-logs")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
public class AuditLogController {

    private final AuditLogService auditLogService;

    @GetMapping
    public String viewAuditLogs(
            @RequestParam(required = false) String userName,
            @RequestParam(required = false) String userRole,
            @RequestParam(required = false) String action,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(defaultValue = "0") int page,
            Model model) {

        // Convert dates into LocalDateTime

        LocalDateTime startDateTime = startDate != null
                ? startDate.atStartOfDay() : null;

        LocalDateTime endDateTime = endDate != null
                ? endDate.plusDays(1).atStartOfDay().minusNanos(1) : null;

        // Normalize filter values

        userName = (userName == null || userName.isBlank())
                ? null : userName.trim();

        userRole = (userRole == null || userRole.isBlank())
                ? null : userRole;

        action = (action == null || action.isBlank())
                ? null : action;

        // Prevent invalid page numbers

        if (page < 0) {
            page = 0;
        }

        // Display 10 records per page, newest first

        Pageable pageable = PageRequest.of(
                page,
                10,
                Sort.by(Sort.Direction.DESC, "createdAt")
        );

        // Retrieve filtered audit logs

        Page<AuditLog> auditLogPage =
                auditLogService.getFilteredLogs(
                        userName,
                        userRole,
                        action,
                        startDateTime,
                        endDateTime,
                        pageable
                );

        // Send data to Thymeleaf

        model.addAttribute("auditLogs", auditLogPage.getContent());

        model.addAttribute("auditLogPage", auditLogPage);

        model.addAttribute("userName", userName);
        model.addAttribute("userRole", userRole);
        model.addAttribute("action", action);
        model.addAttribute("startDate", startDate);
        model.addAttribute("endDate", endDate);

        return "admin-audit-logs";
    }
}
