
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
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/admins")
@RequiredArgsConstructor
public class AdminAdminController {

    private final UserService userService;
    private final AuditLogService auditLogService;

    // Display all regular administrators
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @GetMapping
    public String viewAllAdmins(
            Model model,
            Authentication authentication) {

        List<User> admins = userService.getAllUsers()
                .stream()
                .filter(user -> user.getRole() == Role.ADMIN)
                .toList();

        boolean isSuperAdmin = authentication.getAuthorities()
                .stream()
                .anyMatch(a -> a.getAuthority()
                        .equals("ROLE_SUPER_ADMIN"));

        model.addAttribute("admins", admins);
        model.addAttribute("isSuperAdmin", isSuperAdmin);

        return "admin-admins";
    }

    // Only Super Admin can activate or deactivate administrators
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @PostMapping("/{id}/status")
    public String updateAdminStatus(
            @PathVariable Long id,
            @RequestParam boolean active,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        User admin = userService.getUserById(id)
                .orElseThrow(() ->
                new RuntimeException("Admin not found"));

        // Only regular ADMIN accounts can be modified here
        if (admin.getRole() != Role.ADMIN) {
            throw new IllegalArgumentException(
                    "Invalid admin account");
        }

        // Prevent self-deactivation
        if (!active &&
                admin.getEmail().equals(authentication.getName())) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "You cannot deactivate your own admin account.");

            return "redirect:/admin/admins";
        }

        // Prevent deactivating the last active regular admin
        if (!active) {

            long activeAdminCount = userService.getAllUsers()
                    .stream()
                    .filter(user -> user.getRole() == Role.ADMIN)
                    .filter(User::isActive)
                    .count();

            if (activeAdminCount <= 1) {

                redirectAttributes.addFlashAttribute(
                        "errorMessage",
                        "The last active admin cannot be deactivated.");

                return "redirect:/admin/admins";
            }
        }

        // Capture previous status
        boolean previousStatus = admin.isActive();

        // Update account status
        userService.updateUserStatus(id, active);

        // Save audit log only when status actually changes
        if (previousStatus != active) {

            User currentUser = userService
                    .getUserByEmail(authentication.getName())
                    .orElseThrow(() ->
                    new RuntimeException("Logged-in user not found"));

            AuditLog auditLog = new AuditLog();

            auditLog.setUserId(currentUser.getId());
            auditLog.setUserName(currentUser.getFullName());
            auditLog.setUserRole(currentUser.getRole().name());

            auditLog.setAction(
                    active
                    ? "USER_ACTIVATED"
                    : "USER_DEACTIVATED"
            );

            auditLog.setEntityType("USER");
            auditLog.setEntityId(admin.getId());

            auditLog.setDescription(
                    currentUser.getFullName()
                    + " (" + currentUser.getRole().name() + ") "
                    + (active ? "activated" : "deactivated")
                    + " the account of "
                    + admin.getFullName()
                    + " (" + admin.getEmail() + ")."
            );

            auditLogService.saveLog(auditLog);
        }

        redirectAttributes.addFlashAttribute(
                "successMessage",
                active
                ? "Admin activated successfully."
                : "Admin deactivated successfully.");

        return "redirect:/admin/admins";
    }
}
