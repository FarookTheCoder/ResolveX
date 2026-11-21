
package com.supporthub.controller;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.supporthub.entity.Ticket;
import com.supporthub.entity.User;
import com.supporthub.enums.Role;
import com.supporthub.service.TicketService;
import com.supporthub.service.UserService;

import lombok.RequiredArgsConstructor;

@Controller
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
public class AdminTicketAssignmentController {

    private final TicketService ticketService;
    private final UserService userService;

    @GetMapping("/admin/ticket-assignment")
    public String viewTicketAssignment(Model model) {

        List<Ticket> tickets = ticketService.getAllTickets();

        // Get active Support Agents only
        List<User> agents = userService.getAllUsers()
                .stream()
                .filter(user -> user.getRole() == Role.SUPPORT_AGENT)
                .filter(User::isActive)
                .collect(Collectors.toList());

        // Separate assigned and unassigned tickets
        List<Ticket> assignedTickets = tickets.stream()
                .filter(ticket -> ticket.getAssignedAgentId() != null)
                .collect(Collectors.toList());

        List<Ticket> unassignedTickets = tickets.stream()
                .filter(ticket -> ticket.getAssignedAgentId() == null)
                .collect(Collectors.toList());

        model.addAttribute("tickets", tickets);
        model.addAttribute("agents", agents);
        model.addAttribute("assignedTickets", assignedTickets);
        model.addAttribute("unassignedTickets", unassignedTickets);

        model.addAttribute("totalTickets", tickets.size());
        model.addAttribute("assignedCount", assignedTickets.size());
        model.addAttribute("unassignedCount", unassignedTickets.size());
        model.addAttribute("activeAgentCount", agents.size());

        return "admin-ticket-assignment";
    }
}
