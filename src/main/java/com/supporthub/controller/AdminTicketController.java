
package com.supporthub.controller;

import com.supporthub.entity.Notification;
import com.supporthub.entity.Ticket;
import com.supporthub.entity.TicketComment;
import com.supporthub.entity.AuditLog;
import com.supporthub.entity.InternalNote;
import com.supporthub.entity.User;

import com.supporthub.enums.Role;
import com.supporthub.enums.TicketPriority;

import com.supporthub.service.TicketService;
import com.supporthub.service.UserService;
import com.supporthub.service.NotificationService;
import com.supporthub.service.TicketCommentService;
import com.supporthub.service.AuditLogService;
import com.supporthub.service.InternalNoteService;

import lombok.RequiredArgsConstructor;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/admin/tickets")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
public class AdminTicketController {

    private final TicketService ticketService;
    private final UserService userService;
    private final TicketCommentService ticketCommentService;
    private final NotificationService notificationService;
    private final InternalNoteService internalNoteService;
    private final AuditLogService auditLogService;

    // View all tickets
    @GetMapping
    public String viewAllTickets(Model model) {

        List<Ticket> tickets = ticketService.getAllTickets();

        List<User> agents = userService.getAllUsers()
                .stream()
                .filter(user -> user.getRole() == Role.SUPPORT_AGENT)
                .filter(User::isActive)
                .collect(Collectors.toList());

        model.addAttribute("tickets", tickets);
        model.addAttribute("agents", agents);
        model.addAttribute("priorities", TicketPriority.values());

        return "admin-tickets";
    }

    // Update ticket priority
    @PostMapping("/{ticketId}/priority")
    public String updateTicketPriority(
            @PathVariable Long ticketId,
            @RequestParam TicketPriority priority,
            Authentication authentication) {

        User admin = userService.getUserByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("Admin not found"));

        Ticket ticket = ticketService.getTicketById(ticketId)
                .orElseThrow(() -> new RuntimeException("Ticket not found"));

        TicketPriority oldPriority = ticket.getPriority();

        if (oldPriority != priority) {

            ticketService.updateTicketPriority(ticketId, priority);

            AuditLog auditLog = new AuditLog();

            auditLog.setUserId(admin.getId());
            auditLog.setUserName(admin.getFullName());
            auditLog.setUserRole(admin.getRole().name());
            auditLog.setAction("TICKET_PRIORITY_UPDATED");
            auditLog.setEntityType("TICKET");
            auditLog.setEntityId(ticketId);

            auditLog.setDescription(
                    "Ticket #" + ticketId
                    + " priority changed from "
                    + oldPriority
                    + " to "
                    + priority
                    + " by "
                    + admin.getFullName());

            auditLogService.saveLog(auditLog);
        }

        return "redirect:/admin/tickets";
    }

    // Assign or reassign ticket to Support Agent
    @PostMapping("/{ticketId}/assign")
    public String assignTicket(
            @PathVariable Long ticketId,
            @RequestParam Long agentId,
            @RequestParam(required = false, defaultValue = "tickets") String source,
            Authentication authentication) {

        User admin = userService.getUserByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("Admin not found"));

        ticketService.assignTicketToAgent(ticketId, agentId, admin.getId());

        User agent = userService.getUserById(agentId)
                .orElseThrow(() -> new RuntimeException("Agent not found"));

        Notification notification = new Notification();

        notification.setUserId(agent.getId());
        notification.setTicketId(ticketId);
        notification.setMessage(
                "Ticket #" + ticketId
                + " has been assigned to you by "
                + admin.getFullName() + ".");

        notificationService.createNotification(notification);

        AuditLog auditLog = new AuditLog();

        auditLog.setUserId(admin.getId());
        auditLog.setUserName(admin.getFullName());
        auditLog.setUserRole(admin.getRole().name());
        auditLog.setAction("TICKET_ASSIGNED");
        auditLog.setEntityType("TICKET");
        auditLog.setEntityId(ticketId);

        auditLog.setDescription(
                "Ticket #" + ticketId
                + " assigned to Support Agent "
                + agent.getFullName()
                + " by " + admin.getFullName());

        auditLogService.saveLog(auditLog);

        if ("assignment".equals(source)) {
            return "redirect:/admin/ticket-assignment";
        }

        if ("dashboard".equals(source)) {
            return "redirect:/admin/dashboard";
        }

        return "redirect:/admin/tickets";
    }

    // View ticket conversation and internal notes
    @GetMapping("/{ticketId}/comments")
    public String viewTicketComments(
            @PathVariable Long ticketId,
            Model model) {

        Ticket ticket = ticketService.getTicketById(ticketId)
                .orElseThrow(() -> new RuntimeException("Ticket not found"));

        List<TicketComment> comments =
                ticketCommentService.getCommentsByTicket(ticketId);

        List<InternalNote> internalNotes =
                internalNoteService.getNotesByTicket(ticketId);

        Map<Long, String> commentAuthors = comments.stream()
                .collect(Collectors.toMap(
                        TicketComment::getUserId,
                        comment -> userService.getUserById(comment.getUserId())
                                .map(User::getFullName)
                                .orElse("Unknown User"),
                        (existing, replacement) -> existing
                ));

        Map<Long, String> noteAuthors = internalNotes.stream()
                .collect(Collectors.toMap(
                        InternalNote::getUserId,
                        note -> userService.getUserById(note.getUserId())
                                .map(User::getFullName)
                                .orElse("Unknown User"),
                        (existing, replacement) -> existing
                ));

        model.addAttribute("ticket", ticket);
        model.addAttribute("comments", comments);
        model.addAttribute("commentAuthors", commentAuthors);

        model.addAttribute("internalNotes", internalNotes);
        model.addAttribute("noteAuthors", noteAuthors);

        return "admin-ticket-comments";
    }

    // Add internal note as Admin or Super Admin
    @PostMapping("/{ticketId}/internal-notes")
    public String addInternalNote(
            @PathVariable Long ticketId,
            @RequestParam String note,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        User admin = userService.getUserByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (note == null || note.isBlank()) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Internal note cannot be empty.");

            return "redirect:/admin/tickets/" + ticketId + "/comments";
        }

        if (note.trim().length() > 2000) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Internal note cannot exceed 2000 characters.");

            return "redirect:/admin/tickets/" + ticketId + "/comments";
        }

        ticketService.getTicketById(ticketId)
                .orElseThrow(() -> new RuntimeException("Ticket not found"));

        InternalNote internalNote = new InternalNote();

        internalNote.setTicketId(ticketId);
        internalNote.setUserId(admin.getId());
        internalNote.setNote(note.trim());

        internalNoteService.addNote(internalNote);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Internal note added successfully.");

        return "redirect:/admin/tickets/" + ticketId + "/comments";
    }
}
