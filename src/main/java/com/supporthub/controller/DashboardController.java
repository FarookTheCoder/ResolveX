
package com.supporthub.controller;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.supporthub.entity.Ticket;
import com.supporthub.entity.User;
import com.supporthub.enums.Role;
import com.supporthub.enums.TicketStatus;
import com.supporthub.repository.TicketRepository;
import com.supporthub.repository.UserRepository;
import com.supporthub.service.NotificationService;
import com.supporthub.service.TicketService;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class DashboardController {

    private final TicketRepository ticketRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final TicketService ticketService;

    public DashboardController(
            TicketRepository ticketRepository,
            UserRepository userRepository,
            NotificationService notificationService,
            TicketService ticketService) {

        this.ticketRepository = ticketRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.ticketService = ticketService;
    }

    // Dashboard Redirect
    @GetMapping("/dashboard")
    public String showDashboard(Authentication authentication) {

        if (authentication.getAuthorities().stream()
                .anyMatch(a ->
                    a.getAuthority().equals("ROLE_SUPER_ADMIN") ||
                    a.getAuthority().equals("ROLE_ADMIN"))) {

            return "redirect:/admin/dashboard";
        }

        if (authentication.getAuthorities().stream()
                .anyMatch(a ->
                    a.getAuthority().equals("ROLE_SUPPORT_AGENT"))) {

            return "redirect:/agent/dashboard";
        }

        return "redirect:/employee/dashboard";
    }

    // Employee Dashboard
    @GetMapping("/employee/dashboard")
    public String employeeDashboard(
            Authentication authentication, Model model) {

        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        long userId = user.getId();

        model.addAttribute("fullName", user.getFullName());

        model.addAttribute("unreadCount",
                notificationService.getUnreadCount(userId));

        model.addAttribute("totalTickets",
                ticketRepository.countByCreatedBy(userId));

        model.addAttribute("resolvedTickets",
                ticketRepository.countByCreatedByAndStatusIn(
                        userId,
                        List.of(TicketStatus.RESOLVED, TicketStatus.CLOSED)));

        long activeTickets =
                ticketRepository.countByCreatedByAndStatus(
                        userId, TicketStatus.CREATED)
              + ticketRepository.countByCreatedByAndStatus(
                        userId, TicketStatus.ASSIGNED)
              + ticketRepository.countByCreatedByAndStatus(
                        userId, TicketStatus.IN_PROGRESS)
              + ticketRepository.countByCreatedByAndStatus(
                        userId, TicketStatus.REOPENED);

        model.addAttribute("activeTickets", activeTickets);

        return "employee-dashboard";
    }

    // Support Agent Dashboard
    @GetMapping("/agent/dashboard")
    public String agentDashboard(
            Authentication authentication, Model model) {

        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        long agentId = user.getId();

        model.addAttribute("fullName", user.getFullName());

        model.addAttribute("unreadCount",
                notificationService.getUnreadCount(agentId));

        model.addAttribute("assignedTickets",
                ticketRepository.countByAssignedAgentId(agentId));

        long pendingTickets =
                ticketRepository.countByAssignedAgentIdAndStatus(
                        agentId, TicketStatus.ASSIGNED)
              + ticketRepository.countByAssignedAgentIdAndStatus(
                        agentId, TicketStatus.REOPENED);

        model.addAttribute("pendingTickets", pendingTickets);

        model.addAttribute("inProgressTickets",
                ticketRepository.countByAssignedAgentIdAndStatus(
                        agentId, TicketStatus.IN_PROGRESS));

        // Lifetime resolved count
        // Includes tickets subsequently closed by employees
        model.addAttribute("resolvedTickets",
                ticketService.countResolvedTicketsByAgent(agentId));

        return "agent-dashboard";
    }

    // Admin and Super Admin Dashboard
    @GetMapping("/admin/dashboard")
    public String adminDashboard(
            Authentication authentication, Model model) {

        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        model.addAttribute("fullName", user.getFullName());

        model.addAttribute("unreadCount",
                notificationService.getUnreadCount(user.getId()));

        model.addAttribute("totalUsers", userRepository.count());

        model.addAttribute("totalAgents",
                userRepository.countByRole(Role.SUPPORT_AGENT));

        model.addAttribute("totalTickets", ticketRepository.count());

        model.addAttribute("resolvedTickets",
                ticketRepository.countByStatusIn(
                        List.of(TicketStatus.RESOLVED, TicketStatus.CLOSED)));

        model.addAttribute("isSuperAdmin",
                user.getRole() == Role.SUPER_ADMIN);


        // Active ticket statuses for SLA and escalation tracking
        List<TicketStatus> activeStatuses = List.of(
                TicketStatus.CREATED,
                TicketStatus.ASSIGNED,
                TicketStatus.IN_PROGRESS,
                TicketStatus.REOPENED
        );

        // Count active escalated tickets
        model.addAttribute("escalatedTicketsCount",
                ticketRepository.countByEscalatedTrueAndStatusIn(
                        activeStatuses));

        // Fetch active escalated tickets, newest escalation first
        List<Ticket> escalatedTickets =
                ticketRepository
                        .findByEscalatedTrueAndStatusInOrderByEscalatedAtDesc(
                                activeStatuses);


        // Fetch support agent names
        Map<Long, String> agentNames = new HashMap<>();

        for (User agent : userRepository.findAll()) {

            if (agent.getRole() == Role.SUPPORT_AGENT) {
                agentNames.put(agent.getId(), agent.getFullName());
            }
        }

        // Attach assigned agent names to escalated tickets
        for (Ticket ticket : escalatedTickets) {

            if (ticket.getAssignedAgentId() != null) {

                String agentName = agentNames.getOrDefault(
                        ticket.getAssignedAgentId(),
                        "Agent Not Found");

                ticket.setAssignedAgentName(agentName);

            } else {

                ticket.setAssignedAgentName("Not Assigned");
            }
        }

        model.addAttribute("escalatedTickets", escalatedTickets);
        
     // Get active Support Agents for escalated ticket reassignment
        List<User> agents = userRepository.findAll()
                .stream()
                .filter(agent -> agent.getRole() == Role.SUPPORT_AGENT
                        && agent.isActive())
                .toList();

        model.addAttribute("agents", agents);

        return "admin-dashboard";
    }
}
