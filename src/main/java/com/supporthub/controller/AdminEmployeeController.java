
package com.supporthub.controller;

import java.util.List;

import com.supporthub.entity.AuditLog;
import com.supporthub.entity.User;
import com.supporthub.enums.Role;
import com.supporthub.service.AuditLogService;
import com.supporthub.service.UserService;

import lombok.RequiredArgsConstructor;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/admin/employees")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
public class AdminEmployeeController {

    private final UserService userService;
    private final AuditLogService auditLogService;

    // View all employees
    @GetMapping
    public String viewAllEmployees(Model model) {

        List<User> employees = userService.getAllUsers()
                .stream()
                .filter(user -> user.getRole() == Role.EMPLOYEE)
                .toList();

        model.addAttribute("employees", employees);

        return "admin-employees";
    }

    // Activate or deactivate employee
    @PostMapping("/{id}/status")
    public String updateEmployeeStatus(
            @PathVariable Long id,
            @RequestParam boolean active,
            Authentication authentication) {

        User employee = userService.getUserById(id)
                .orElseThrow(() ->
                new RuntimeException("Employee not found"));

        // Only allow employee account status changes
        if (employee.getRole() != Role.EMPLOYEE) {
            throw new IllegalArgumentException(
                    "Invalid employee account");
        }

        // Capture previous status
        boolean previousStatus = employee.isActive();

        // Update employee status
        userService.updateUserStatus(id, active);

        // Create audit log only when status changes
        if (previousStatus != active) {

            AuditLog auditLog = new AuditLog();

            User currentUser = userService
                    .getUserByEmail(authentication.getName())
                    .orElseThrow(() ->
                    new RuntimeException("Logged-in user not found"));

            auditLog.setUserId(currentUser.getId());
            auditLog.setUserName(currentUser.getFullName());
            auditLog.setUserRole(currentUser.getRole().name());

            auditLog.setAction(
                    active
                    ? "USER_ACTIVATED"
                    : "USER_DEACTIVATED"
            );

            auditLog.setEntityType("USER");
            auditLog.setEntityId(employee.getId());

            auditLog.setDescription(
                    currentUser.getFullName()
                    + " (" + currentUser.getRole().name() + ") "
                    + (active ? "activated" : "deactivated")
                    + " the account of "
                    + employee.getFullName()
                    + " (" + employee.getEmail() + ")."
            );

            auditLogService.saveLog(auditLog);
        }

        return "redirect:/admin/employees";
    }
}
