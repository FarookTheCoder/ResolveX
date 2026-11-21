
package com.supporthub.controller;

import java.util.List;

import com.supporthub.entity.User;
import com.supporthub.enums.Role;
import com.supporthub.service.UserService;

import lombok.RequiredArgsConstructor;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/admin/agents")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
public class AdminAgentController {

    private final UserService userService;

    // View all support agents
    @GetMapping
    public String viewAllAgents(Model model) {

        List<User> agents = userService.getAllUsers()
                .stream()
                .filter(user -> user.getRole() == Role.SUPPORT_AGENT)
                .toList();

        model.addAttribute("agents", agents);

        return "admin-agents";
    }

    // Activate or deactivate support agent
    @PostMapping("/{id}/status")
    public String updateAgentStatus(
            @PathVariable Long id,
            @RequestParam boolean active) {

        User agent = userService.getUserById(id)
                .orElseThrow(() -> new RuntimeException("Agent not found"));

        // Only allow support agent account status changes
        if (agent.getRole() != Role.SUPPORT_AGENT) {
            throw new IllegalArgumentException("Invalid support agent account");
        }

        userService.updateUserStatus(id, active);

        return "redirect:/admin/agents";
    }
}
