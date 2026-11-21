
package com.supporthub.controller;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.supporthub.entity.Ticket;
import com.supporthub.entity.User;
import com.supporthub.enums.Role;
import com.supporthub.enums.TicketCategory;
import com.supporthub.enums.TicketPriority;
import com.supporthub.enums.TicketStatus;
import com.supporthub.service.TicketService;
import com.supporthub.service.UserService;

import lombok.RequiredArgsConstructor;

@Controller
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
public class AdminReportsController {

    private final TicketService ticketService;
    private final UserService userService;

    @GetMapping("/admin/reports")
    public String viewReports(Model model, Authentication authentication) {

        // Get all tickets
        List<Ticket> tickets = ticketService.getAllTickets();

        long totalTickets = tickets.size();

        // Initialize status counts
        Map<TicketStatus, Long> statusCounts =
                new EnumMap<>(TicketStatus.class);

        for (TicketStatus status : TicketStatus.values()) {
            statusCounts.put(status, 0L);
        }

        // Initialize priority counts
        Map<TicketPriority, Long> priorityCounts =
                new EnumMap<>(TicketPriority.class);

        for (TicketPriority priority : TicketPriority.values()) {
            priorityCounts.put(priority, 0L);
        }

        // Initialize category counts
        Map<TicketCategory, Long> categoryCounts =
                new EnumMap<>(TicketCategory.class);

        for (TicketCategory category : TicketCategory.values()) {
            categoryCounts.put(category, 0L);
        }

        // Calculate ticket statistics
        for (Ticket ticket : tickets) {

            statusCounts.merge(ticket.getStatus(), 1L, Long::sum);

            priorityCounts.merge(ticket.getPriority(), 1L, Long::sum);

            categoryCounts.merge(ticket.getCategory(), 1L, Long::sum);
        }

        // Calculate resolved and unresolved tickets
        long resolvedTickets =
                statusCounts.get(TicketStatus.RESOLVED)
                + statusCounts.get(TicketStatus.CLOSED);

        long unresolvedTickets = totalTickets - resolvedTickets;

        long inProgressTickets =
                statusCounts.get(TicketStatus.IN_PROGRESS);

        // Get all Support Agents and calculate their workload
        List<User> users = userService.getAllUsers();

        List<Map<String, Object>> agentWorkloads = new ArrayList<>();

        for (User user : users) {

            if (user.getRole() == Role.SUPPORT_AGENT) {

                long assignedCount = tickets.stream()
                        .filter(ticket ->
                                ticket.getAssignedAgentId() != null
                                && ticket.getAssignedAgentId()
                                        .equals(user.getId()))
                        .count();

                Map<String, Object> workload = new HashMap<>();

                workload.put("agentName", user.getFullName());
                workload.put("agentEmail", user.getEmail());
                workload.put("assignedCount", assignedCount);
                workload.put("active", user.isActive());

                agentWorkloads.add(workload);
            }
        }

        // Super Admin navigation visibility
        User currentUser = userService.getUserByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        model.addAttribute(
                "isSuperAdmin",
                currentUser.getRole() == Role.SUPER_ADMIN
        );

        // Add report data to the page
        model.addAttribute("totalTickets", totalTickets);
        model.addAttribute("resolvedTickets", resolvedTickets);
        model.addAttribute("unresolvedTickets", unresolvedTickets);
        model.addAttribute("inProgressTickets", inProgressTickets);

        model.addAttribute("statusCounts", statusCounts);
        model.addAttribute("priorityCounts", priorityCounts);
        model.addAttribute("categoryCounts", categoryCounts);
        model.addAttribute("agentWorkloads", agentWorkloads);

        return "admin-reports";
    }
}
