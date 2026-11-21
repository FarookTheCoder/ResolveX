
package com.supporthub.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import com.supporthub.entity.User;
import com.supporthub.enums.Role;
import com.supporthub.repository.UserRepository;
import com.supporthub.service.NotificationService;

import lombok.RequiredArgsConstructor;

@Controller
@RequestMapping("/notifications")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
public class NotificationController {

    private final NotificationService notificationService;
    private final UserRepository userRepository;

    @GetMapping
    public String viewNotifications(Authentication authentication, Model model) {

        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        model.addAttribute("notifications",
                notificationService.getUserNotifications(user.getId()));

        model.addAttribute("unreadCount",
                notificationService.getUnreadCount(user.getId()));

        return "notifications";
    }

    @PostMapping("/{id}/read")
    public String markAsRead(@PathVariable Long id,
                             Authentication authentication) {

        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        notificationService.markAsRead(id, user.getId());

        return "redirect:/notifications";
    }

    @PostMapping("/{id}/open")
    public String openNotification(@PathVariable Long id,
                                   Authentication authentication) {

        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        notificationService.markAsRead(id, user.getId());

        Long ticketId = notificationService
                .getUserNotifications(user.getId())
                .stream()
                .filter(notification -> notification.getId().equals(id))
                .findFirst()
                .orElseThrow(() -> new RuntimeException("Notification not found"))
                .getTicketId();

        Role role = user.getRole();

        if (role == Role.EMPLOYEE) {
            return "redirect:/employee/tickets/" + ticketId;
        }

        if (role == Role.SUPPORT_AGENT) {
            return "redirect:/agent/tickets/" + ticketId + "/comments";
        }

        if (role == Role.ADMIN || role == Role.SUPER_ADMIN) {
            return "redirect:/admin/tickets/" + ticketId + "/comments";
        }

        return "redirect:/notifications";
    }

    @PostMapping("/read-all")
    public String markAllAsRead(Authentication authentication) {

        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        notificationService.markAllAsRead(user.getId());

        return "redirect:/notifications";
    }
}
