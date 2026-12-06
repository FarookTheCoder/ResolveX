
package com.supporthub.controller;

import java.util.List;

import com.supporthub.entity.AuditLog;
import com.supporthub.entity.User;
import com.supporthub.dto.AdminCreationRequest;
import com.supporthub.enums.Role;
import com.supporthub.service.AuditLogService;
import com.supporthub.service.UserService;

import lombok.RequiredArgsConstructor;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/users")
@RequiredArgsConstructor
public class AdminUserController {

    private final UserService userService;
    private final AuditLogService auditLogService;

    // View all users
    @GetMapping
    public String viewAllUsers(
            Model model,
            Authentication authentication) {

        User currentUser = userService
                .getUserByEmail(authentication.getName())
                .orElseThrow(() ->
                        new RuntimeException("Logged-in user not found"));

        model.addAttribute("users", userService.getAllUsers());
        model.addAttribute("currentUserId", currentUser.getId());
        model.addAttribute("currentUserRole", currentUser.getRole().name());

        return "admin-users";
    }

    // View individual user details
    @GetMapping("/{id}")
    public String viewUserDetails(
            @PathVariable Long id,
            @RequestParam(defaultValue = "/admin/users") String returnUrl,
            Model model) {

        User user = userService.getUserById(id)
                .orElseThrow(() ->
                        new RuntimeException("User not found"));

        // Allow only valid admin navigation destinations
        if (!List.of(
                "/admin/employees",
                "/admin/agents",
                "/admin/admins",
                "/admin/users",
                "/admin/dashboard"
        ).contains(returnUrl)) {

            returnUrl = "/admin/dashboard";
        }

        model.addAttribute("user", user);
        model.addAttribute("returnUrl", returnUrl);

        return "admin-user-details";
    }

    // Show Create Admin page - Super Admin only
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @GetMapping("/create-admin")
    public String showCreateAdminPage(Model model) {

        model.addAttribute("adminRequest", new AdminCreationRequest());

        return "admin-create-admin";
    }

    // Create Admin - Super Admin only
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @PostMapping("/create-admin")
    public String createAdmin(
            @Valid @ModelAttribute("adminRequest") AdminCreationRequest request,
            BindingResult bindingResult,
            Model model,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            model.addAttribute("errorMessage",
                    bindingResult.getAllErrors().get(0).getDefaultMessage());
            return "admin-create-admin";
        }

        try {

            User createdAdmin = userService.createAdmin(
                    request.getFullName(),
                    request.getEmail(),
                    request.getPassword(),
                    request.getSkills());

            AuditLog auditLog = new AuditLog();

            auditLog.setUserId(getCurrentUserId(authentication));
            auditLog.setUserName(authentication.getName());
            auditLog.setUserRole("SUPER_ADMIN");
            auditLog.setAction("ADMIN_CREATED");
            auditLog.setEntityType("USER");
            auditLog.setEntityId(createdAdmin.getId());

            auditLog.setDescription(
                    "Super Admin " + authentication.getName()
                    + " created a new Admin account for "
                    + createdAdmin.getFullName()
                    + " (" + createdAdmin.getEmail() + ")."
            );

            auditLogService.saveLog(auditLog);

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Admin account created successfully.");

            return "redirect:/admin/admins";

        } catch (IllegalArgumentException e) {

            model.addAttribute("errorMessage", e.getMessage());
            return "admin-create-admin";
        }
    }

    // Activate or deactivate employees and support agents
    @PostMapping("/{id}/status")
    public String updateUserStatus(
            @PathVariable Long id,
            @RequestParam boolean active,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        User user = userService.getUserById(id)
                .orElseThrow(() ->
                        new RuntimeException("User not found"));

        // Admin accounts must be managed through the
        // Super Admin-only Manage Admins page.
        if (user.getRole() == Role.ADMIN ||
                user.getRole() == Role.SUPER_ADMIN) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "You cannot modify this administrator account here.");

            return "redirect:/admin/users";
        }

        // Prevent self-deactivation
        if (!active &&
                user.getEmail().equals(authentication.getName())) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "You cannot deactivate your own account.");

            return "redirect:/admin/users";
        }

        // Capture previous status before updating
        boolean previousStatus = user.isActive();

        userService.updateUserStatus(id, active);

        // Save audit log only when the status actually changes
        if (previousStatus != active) {

            AuditLog auditLog = new AuditLog();

            auditLog.setUserId(getCurrentUserId(authentication));
            auditLog.setUserName(authentication.getName());
            auditLog.setUserRole(getCurrentUserRole(authentication));

            auditLog.setAction(
                    active ? "USER_ACTIVATED" : "USER_DEACTIVATED"
            );

            auditLog.setEntityType("USER");
            auditLog.setEntityId(user.getId());

            auditLog.setDescription(
                    authentication.getName()
                    + " (" + getCurrentUserRole(authentication) + ") "
                    + (active ? "activated" : "deactivated")
                    + " the account of "
                    + user.getFullName()
                    + " (" + user.getEmail() + ")."
            );

            auditLogService.saveLog(auditLog);
        }

        redirectAttributes.addFlashAttribute(
                "successMessage",
                active
                        ? "User activated successfully."
                        : "User deactivated successfully.");

        return "redirect:/admin/users";
    }

    // Change user role and record the action in Audit Logs
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    @PostMapping("/{id}/role")
    public String updateUserRole(
            @PathVariable Long id,
            @RequestParam String role,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        User targetUser = userService.getUserById(id)
                .orElseThrow(() ->
                        new RuntimeException("User not found"));

        User currentUser = userService
                .getUserByEmail(authentication.getName())
                .orElseThrow(() ->
                        new RuntimeException("Logged-in user not found"));

        // Prevent changing your own role
        if (targetUser.getId().equals(currentUser.getId())) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "You cannot change your own role.");

            return "redirect:/admin/users";
        }

        // Prevent modifying SUPER_ADMIN accounts
        if (targetUser.getRole() == Role.SUPER_ADMIN) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "SUPER_ADMIN accounts cannot be modified here.");

            return "redirect:/admin/users";
        }

        // Validate requested role
        if (role == null || role.isBlank()) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Please select a valid role.");

            return "redirect:/admin/users";
        }

        Role newRole;

        try {

            newRole = Role.valueOf(role);

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Invalid role selected.");

            return "redirect:/admin/users";
        }

        // SUPER_ADMIN cannot be assigned through this feature
        if (newRole == Role.SUPER_ADMIN) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "You cannot assign the SUPER_ADMIN role.");

            return "redirect:/admin/users";
        }

        // Regular ADMIN can manage only employees and agents
        if (currentUser.getRole() == Role.ADMIN) {

            if (targetUser.getRole() == Role.ADMIN ||
                    newRole == Role.ADMIN) {

                redirectAttributes.addFlashAttribute(
                        "errorMessage",
                        "Only SUPER_ADMIN can modify ADMIN roles.");

                return "redirect:/admin/users";
            }
        }

        // Capture previous role
        Role previousRole = targetUser.getRole();

        // Prevent unnecessary updates
        if (previousRole == newRole) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "The selected role is already assigned.");

            return "redirect:/admin/users";
        }

        // Protect the last active regular ADMIN
        if (targetUser.isActive()
                && previousRole == Role.ADMIN
                && newRole != Role.ADMIN) {

            long activeAdminCount = userService.getAllUsers()
                    .stream()
                    .filter(user ->
                            user.isActive()
                            && user.getRole() == Role.ADMIN)
                    .count();

            if (activeAdminCount <= 1) {

                redirectAttributes.addFlashAttribute(
                        "errorMessage",
                        "The last active admin cannot be demoted. "
                        + "Create or activate another admin first.");

                return "redirect:/admin/users";
            }
        }

        // Update user role
        userService.updateUserRole(id, newRole);

        // Record role change in Audit Logs
        AuditLog auditLog = new AuditLog();

        auditLog.setUserId(currentUser.getId());
        auditLog.setUserName(currentUser.getFullName());
        auditLog.setUserRole(currentUser.getRole().name());
        auditLog.setAction("ROLE_CHANGED");
        auditLog.setEntityType("USER");
        auditLog.setEntityId(targetUser.getId());

        auditLog.setDescription(
                currentUser.getFullName()
                + " (" + currentUser.getRole()
                + ") changed the role of "
                + targetUser.getFullName()
                + " from " + previousRole
                + " to " + newRole + "."
        );

        auditLogService.saveLog(auditLog);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "User role updated successfully.");

        return "redirect:/admin/users";
    }

    // Get currently logged-in user's ID
    private Long getCurrentUserId(Authentication authentication) {

        return userService.getAllUsers()
                .stream()
                .filter(user ->
                        user.getEmail().equals(authentication.getName()))
                .map(User::getId)
                .findFirst()
                .orElse(null);
    }

    // Get currently logged-in user's role
    private String getCurrentUserRole(Authentication authentication) {

        return authentication.getAuthorities()
                .stream()
                .filter(authority ->
                        authority.getAuthority().startsWith("ROLE_"))
                .map(authority ->
                        authority.getAuthority().substring(5))
                .findFirst()
                .orElse("UNKNOWN");
    }

}
