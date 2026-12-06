package com.supporthub.controller;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.supporthub.dto.TicketRequest;
import com.supporthub.entity.AuditLog;
import com.supporthub.entity.Notification;
import com.supporthub.entity.Ticket;
import com.supporthub.entity.TicketComment;
import com.supporthub.entity.TicketHistory;
import com.supporthub.entity.User;
import com.supporthub.enums.Role;
import com.supporthub.enums.TicketCategory;
import com.supporthub.enums.TicketPriority;
import com.supporthub.enums.TicketStatus;
import com.supporthub.service.AuditLogService;
import com.supporthub.service.NotificationService;
import com.supporthub.service.TicketCommentService;
import com.supporthub.service.TicketHistoryService;
import com.supporthub.service.TicketService;
import com.supporthub.service.UserService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Controller
@RequestMapping("/employee/tickets")
@RequiredArgsConstructor
public class TicketController {

    private final TicketService ticketService;
    private final UserService userService;
    private final TicketCommentService ticketCommentService;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;
    private final TicketHistoryService ticketHistoryService;

    // Display Create Ticket Page
    @GetMapping("/new")
    public String showCreateTicketPage(Model model) {

        model.addAttribute("ticketRequest", new TicketRequest());
        model.addAttribute("categories", TicketCategory.values());
        model.addAttribute("priorities", TicketPriority.values());

        return "create-ticket";
    }

    // Create New Ticket
    @PostMapping("/create")
    public String createTicket(
            @Valid @ModelAttribute("ticketRequest") TicketRequest request,
            BindingResult result,
            Authentication authentication,
            Model model) {

        if (result.hasErrors()) {

            model.addAttribute("categories", TicketCategory.values());
            model.addAttribute("priorities", TicketPriority.values());

            return "create-ticket";
        }

        User user = userService.getUserByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        Ticket ticket = new Ticket();

        ticket.setTitle(request.getTitle());
        ticket.setDescription(request.getDescription());
        ticket.setCategory(request.getCategory());
        ticket.setPriority(request.getPriority());
        ticket.setCreatedBy(user.getId());

        ticketService.createTicket(ticket);

        // Notify active Admin and Super Admin users.
        List<User> admins = userService.getAllUsers()
                .stream()
                .filter(u -> u.getRole() == Role.ADMIN
                        || u.getRole() == Role.SUPER_ADMIN)
                .filter(User::isActive)
                .toList();

        for (User admin : admins) {

            Notification notification = new Notification();

            notification.setUserId(admin.getId());
            notification.setTicketId(ticket.getId());

            notification.setMessage(
                    "New ticket #" + ticket.getId()
                    + " has been raised by " + user.getFullName() + ".");

            notificationService.createNotification(notification);
        }

        return "redirect:/employee/dashboard";
    }

    // Employee Ticket History
    @GetMapping
    public String viewMyTickets(
            Authentication authentication,
            Model model) {

        User user = userService.getUserByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        List<Ticket> tickets =
                ticketService.getTicketsByUser(user.getId());

        model.addAttribute("tickets", tickets);
        model.addAttribute("totalTickets", tickets.size());

        model.addAttribute("resolvedTickets",
                tickets.stream()
                        .filter(t -> t.getStatus() == TicketStatus.RESOLVED)
                        .count());

        model.addAttribute("closedTickets",
                tickets.stream()
                        .filter(t -> t.getStatus() == TicketStatus.CLOSED)
                        .count());

        model.addAttribute("inProgressTickets",
                tickets.stream()
                        .filter(t -> t.getStatus() == TicketStatus.IN_PROGRESS)
                        .count());

        model.addAttribute("reopenedTickets",
                tickets.stream()
                        .filter(t -> t.getStatus() == TicketStatus.REOPENED)
                        .count());

        return "my-tickets";
    }

    // View Ticket Details
    @GetMapping("/{ticketId}")
    public String viewTicketDetails(
            @PathVariable Long ticketId,
            Authentication authentication,
            Model model) {

        User user = userService.getUserByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        Ticket ticket = ticketService.getTicketById(ticketId)
                .orElseThrow(() -> new RuntimeException("Ticket not found"));

        if (!ticket.getCreatedBy().equals(user.getId())) {

            throw new org.springframework.security.access.AccessDeniedException(
                    "You are not allowed to view this ticket");
        }

        model.addAttribute("ticket", ticket);

        model.addAttribute(
                "comments",
                ticketCommentService.getCommentsByTicket(ticketId));

        return "ticket-details";
    }

    // View Complete Ticket Status History
    @GetMapping("/{ticketId}/history")
    public String viewTicketHistory(
            @PathVariable Long ticketId,
            Authentication authentication,
            Model model) {

        User user = userService.getUserByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        Ticket ticket = ticketService.getTicketById(ticketId)
                .orElseThrow(() -> new RuntimeException("Ticket not found"));

        if (!ticket.getCreatedBy().equals(user.getId())) {

            throw new org.springframework.security.access.AccessDeniedException(
                    "You are not allowed to view this ticket history");
        }

        List<TicketHistory> history =
                ticketHistoryService.getHistoryByTicket(ticketId);

        Map<Long, String> changedByNames = new LinkedHashMap<>();

        for (TicketHistory entry : history) {

            Long changedBy = entry.getChangedBy();

            if (changedBy != null && !changedByNames.containsKey(changedBy)) {

                String fullName = userService.getUserById(changedBy)
                        .map(User::getFullName)
                        .orElse("Unknown User");

                changedByNames.put(changedBy, fullName);
            }
        }

        model.addAttribute("ticket", ticket);
        model.addAttribute("history", history);
        model.addAttribute("changedByNames", changedByNames);

        return "ticket-history";
    }

    // Employee Adds Comment
    @PostMapping("/{ticketId}/comments")
    public String addComment(
            @PathVariable Long ticketId,
            @RequestParam("comment") String commentText,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        User user = userService.getUserByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        Ticket ticket = ticketService.getTicketById(ticketId)
                .orElseThrow(() -> new RuntimeException("Ticket not found"));

        if (!ticket.getCreatedBy().equals(user.getId())) {

            throw new org.springframework.security.access.AccessDeniedException(
                    "You are not allowed to comment on this ticket");
        }

        // Prevent comments on closed tickets.
        if (ticket.getStatus() == TicketStatus.CLOSED) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Comments cannot be added to a closed ticket.");

            return "redirect:/employee/tickets/" + ticketId;
        }

        // Prevent empty comments.
        if (commentText == null || commentText.trim().isEmpty()) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Comment cannot be empty.");

            return "redirect:/employee/tickets/" + ticketId;
        }

        // Prevent comments longer than 2000 characters.
        if (commentText.trim().length() > 2000) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Comment cannot exceed 2000 characters.");

            return "redirect:/employee/tickets/" + ticketId;
        }

        TicketComment ticketComment = new TicketComment();

        ticketComment.setTicketId(ticketId);
        ticketComment.setUserId(user.getId());
        ticketComment.setComment(commentText.trim());

        ticketCommentService.addComment(ticketComment);

        // Notify assigned support agent.
        if (ticket.getAssignedAgentId() != null) {

            Notification notification = new Notification();

            notification.setUserId(ticket.getAssignedAgentId());
            notification.setTicketId(ticketId);

            notification.setMessage(
                    "New comment on ticket #" + ticketId
                    + " from employee " + user.getFullName());

            notificationService.createNotification(notification);
        }

        return "redirect:/employee/tickets/" + ticketId;
    }

    // Employee Reopens Closed Ticket
    @PostMapping("/{ticketId}/reopen")
    public String reopenTicket(
            @PathVariable Long ticketId,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        User user = userService.getUserByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        try {

            Ticket ticket = ticketService.getTicketById(ticketId)
                    .orElseThrow(() -> new RuntimeException("Ticket not found"));

            TicketStatus previousStatus = ticket.getStatus();

            ticketService.reopenClosedTicket(ticketId, user.getId());

            // Save Audit Log.
            AuditLog auditLog = new AuditLog();

            auditLog.setUserId(user.getId());
            auditLog.setUserName(user.getFullName());
            auditLog.setUserRole(user.getRole().name());
            auditLog.setAction("TICKET_REOPENED");
            auditLog.setEntityType("TICKET");
            auditLog.setEntityId(ticketId);

            auditLog.setDescription(
                    "Ticket #" + ticketId
                    + " reopened by Employee " + user.getFullName()
                    + ". Previous status: " + previousStatus
                    + ", new status: REOPENED");

            auditLogService.saveLog(auditLog);

            // Notify active Admin and Super Admin users.
            List<User> admins = userService.getAllUsers()
                    .stream()
                    .filter(u -> u.getRole() == Role.ADMIN
                            || u.getRole() == Role.SUPER_ADMIN)
                    .filter(User::isActive)
                    .toList();

            for (User admin : admins) {

                Notification notification = new Notification();

                notification.setUserId(admin.getId());
                notification.setTicketId(ticketId);

                notification.setMessage(
                        "Ticket #" + ticketId
                        + " has been reopened by employee "
                        + user.getFullName() + ".");

                notificationService.createNotification(notification);
            }

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Your ticket has been reopened successfully.");

        } catch (IllegalStateException |
                org.springframework.security.access.AccessDeniedException e) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    e.getMessage());
        }

        return "redirect:/employee/tickets";
    }

    // Employee Closes Resolved Ticket
    @PostMapping("/{ticketId}/close")
    public String closeTicket(
            @PathVariable Long ticketId,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        User user = userService.getUserByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        Ticket ticket = ticketService.getTicketById(ticketId)
                .orElseThrow(() -> new RuntimeException("Ticket not found"));

        if (!ticket.getCreatedBy().equals(user.getId())) {

            throw new org.springframework.security.access.AccessDeniedException(
                    "You are not allowed to close this ticket");
        }

        if (ticket.getStatus() != TicketStatus.RESOLVED) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Only resolved tickets can be closed.");

            return "redirect:/employee/tickets/" + ticketId;
        }

        TicketStatus previousStatus = ticket.getStatus();

        ticketService.updateTicketStatus(
                ticketId, TicketStatus.CLOSED, user.getId());

        // Save Audit Log.
        AuditLog auditLog = new AuditLog();

        auditLog.setUserId(user.getId());
        auditLog.setUserName(user.getFullName());
        auditLog.setUserRole(user.getRole().name());
        auditLog.setAction("TICKET_CLOSED");
        auditLog.setEntityType("TICKET");
        auditLog.setEntityId(ticketId);

        auditLog.setDescription(
                "Ticket #" + ticketId
                + " closed by Employee " + user.getFullName()
                + ". Previous status: " + previousStatus
                + ", new status: CLOSED");

        auditLogService.saveLog(auditLog);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Ticket closed successfully.");

        return "redirect:/employee/tickets/" + ticketId;
    }
}