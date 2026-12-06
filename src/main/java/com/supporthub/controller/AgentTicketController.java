package com.supporthub.controller;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;

import com.supporthub.entity.User;
import com.supporthub.entity.AuditLog;
import com.supporthub.entity.InternalNote;
import com.supporthub.entity.Notification;
import com.supporthub.entity.Ticket;
import com.supporthub.entity.TicketComment;
import com.supporthub.enums.TicketStatus;
import com.supporthub.service.UserService;
import com.supporthub.service.TicketService;
import com.supporthub.service.AuditLogService;
import com.supporthub.service.InternalNoteService;
import com.supporthub.service.NotificationService;
import com.supporthub.service.SLAService;
import com.supporthub.service.TicketCommentService;

import lombok.RequiredArgsConstructor;

@Controller
@RequestMapping("/agent/tickets")
@RequiredArgsConstructor
@PreAuthorize("hasRole('SUPPORT_AGENT')")
public class AgentTicketController {

    private final TicketService ticketService;
    private final UserService userService;
    private final TicketCommentService ticketCommentService;
    private final NotificationService notificationService;
    private final InternalNoteService internalNoteService;
    private final AuditLogService auditLogService;
    private final SLAService slaService;

    // View only tickets assigned to the logged-in agent
    @GetMapping
    public String viewAssignedTickets(
            Authentication authentication, Model model) {

        User agent = userService.getUserByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("Agent not found"));

        List<Ticket> tickets =
                ticketService.getTicketsByAgent(agent.getId());

        model.addAttribute("tickets", tickets);

        return "agent-tickets";
    }

    // View only IN_PROGRESS tickets assigned to the logged-in agent
    @GetMapping("/in-progress")
    public String viewInProgressTickets(
            Authentication authentication, Model model) {

        User agent = userService.getUserByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("Agent not found"));

        List<Ticket> tickets =
                ticketService.getTicketsByAgent(agent.getId())
                        .stream()
                        .filter(ticket ->
                                ticket.getStatus() == TicketStatus.IN_PROGRESS)
                        .toList();

        model.addAttribute("tickets", tickets);

        return "agent-tickets";
    }

    // View only RESOLVED tickets currently assigned to the agent
    @GetMapping("/resolved")
    public String viewResolvedTickets(
            Authentication authentication, Model model) {

        User agent = userService.getUserByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("Agent not found"));

        List<Ticket> tickets =
                ticketService.getTicketsByAgent(agent.getId())
                        .stream()
                        .filter(ticket ->
                                ticket.getStatus() == TicketStatus.RESOLVED)
                        .toList();

        model.addAttribute("tickets", tickets);

        return "agent-tickets";
    }

    // View permanent resolved-ticket history of the logged-in agent
    @GetMapping("/resolved-history")
    public String viewResolvedTicketHistory(
            Authentication authentication, Model model) {

        User agent = userService.getUserByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("Agent not found"));

        List<Ticket> resolvedHistory =
                ticketService.getResolvedTicketsByAgent(agent.getId());

        Map<Long, String> employeeNames = resolvedHistory.stream()
                .map(Ticket::getCreatedBy)
                .distinct()
                .collect(Collectors.toMap(
                        employeeId -> employeeId,
                        employeeId -> userService.getUserById(employeeId)
                                .map(User::getFullName)
                                .orElse("Unknown Employee")
                ));

        model.addAttribute("tickets", resolvedHistory);
        model.addAttribute("employeeNames", employeeNames);
        model.addAttribute("fullName", agent.getFullName());

        model.addAttribute("totalResolvedTickets",
                ticketService.countResolvedTicketsByAgent(agent.getId()));

        model.addAttribute("unreadCount",
                notificationService.getUnreadCount(agent.getId()));

        return "agent-resolved-history";
    }

    // View conversation of an assigned ticket
    @GetMapping("/{ticketId}/comments")
    public String viewTicketComments(
            @PathVariable Long ticketId,
            Authentication authentication,
            Model model) {

        User agent = userService.getUserByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("Agent not found"));

        Ticket ticket = ticketService.getTicketById(ticketId)
                .orElseThrow(() -> new RuntimeException("Ticket not found"));

        if (!agent.getId().equals(ticket.getAssignedAgentId())) {
            throw new AccessDeniedException(
                    "You are not authorized to view this conversation");
        }

        List<TicketComment> comments =
                ticketCommentService.getCommentsByTicket(ticketId);

        List<InternalNote> internalNotes =
                internalNoteService.getNotesByTicket(ticketId);

        Map<Long, String> noteAuthors = internalNotes.stream()
                .collect(Collectors.toMap(
                        InternalNote::getUserId,
                        note -> userService.getUserById(note.getUserId())
                                .map(User::getFullName)
                                .orElse("Unknown User"),
                        (existing, replacement) -> existing
                ));

        Map<Long, String> commentAuthors = comments.stream()
                .collect(Collectors.toMap(
                        TicketComment::getUserId,
                        comment -> userService.getUserById(comment.getUserId())
                                .map(User::getFullName)
                                .orElse("Unknown User"),
                        (existing, replacement) -> existing
                ));

        model.addAttribute("ticket", ticket);
        model.addAttribute("comments", comments);
        model.addAttribute("commentAuthors", commentAuthors);
        model.addAttribute("internalNotes", internalNotes);
        model.addAttribute("noteAuthors", noteAuthors);

        return "agent-ticket-comments";
    }

    // Add agent reply to ticket conversation
    @PostMapping("/{ticketId}/comments")
    public String addComment(
            @PathVariable Long ticketId,
            @RequestParam("comment") String commentText,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        User agent = userService.getUserByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("Agent not found"));

        Ticket ticket = ticketService.getTicketById(ticketId)
                .orElseThrow(() -> new RuntimeException("Ticket not found"));

        if (!agent.getId().equals(ticket.getAssignedAgentId())) {
            throw new AccessDeniedException(
                    "You are not authorized to comment on this ticket");
        }

        // Prevent comments on closed tickets.
        if (ticket.getStatus() == TicketStatus.CLOSED) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Comments cannot be added to a closed ticket.");

            return "redirect:/agent/tickets/" + ticketId + "/comments";
        }

        // Prevent empty comments.
        if (commentText == null || commentText.trim().isEmpty()) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage", "Comment cannot be empty.");

            return "redirect:/agent/tickets/" + ticketId + "/comments";
        }

        // Prevent comments longer than 2000 characters.
        if (commentText.trim().length() > 2000) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Comment cannot exceed 2000 characters.");

            return "redirect:/agent/tickets/" + ticketId + "/comments";
        }

        TicketComment ticketComment = new TicketComment();

        ticketComment.setTicketId(ticketId);
        ticketComment.setUserId(agent.getId());
        ticketComment.setComment(commentText.trim());

        ticketCommentService.addComment(ticketComment);

        // Record the agent's first public response for SLA tracking
        slaService.recordFirstResponse(ticket);

        Notification notification = new Notification();

        notification.setUserId(ticket.getCreatedBy());
        notification.setTicketId(ticketId);
        notification.setMessage(
                "New reply on ticket #" + ticketId
                + " from support agent " + agent.getFullName());

        notificationService.createNotification(notification);

        redirectAttributes.addFlashAttribute(
                "successMessage", "Reply added successfully.");

        return "redirect:/agent/tickets/" + ticketId + "/comments";
    }

    // Add an internal note to an assigned ticket
    @PostMapping("/{ticketId}/internal-notes")
    public String addInternalNote(
            @PathVariable Long ticketId,
            @RequestParam("note") String noteText,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        User agent = userService.getUserByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("Agent not found"));

        Ticket ticket = ticketService.getTicketById(ticketId)
                .orElseThrow(() -> new RuntimeException("Ticket not found"));

        if (!agent.getId().equals(ticket.getAssignedAgentId())) {
            throw new AccessDeniedException(
                    "You are not authorized to add internal notes to this ticket");
        }

        // Prevent empty internal notes.
        if (noteText == null || noteText.trim().isEmpty()) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage", "Internal note cannot be empty.");

            return "redirect:/agent/tickets/" + ticketId + "/comments";
        }

        // Prevent internal notes longer than 2000 characters.
        if (noteText.trim().length() > 2000) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Internal note cannot exceed 2000 characters.");

            return "redirect:/agent/tickets/" + ticketId + "/comments";
        }

        InternalNote internalNote = new InternalNote();

        internalNote.setTicketId(ticketId);
        internalNote.setUserId(agent.getId());
        internalNote.setNote(noteText.trim());

        internalNoteService.addNote(internalNote);

        redirectAttributes.addFlashAttribute(
                "successMessage", "Internal note added successfully.");

        return "redirect:/agent/tickets/" + ticketId + "/comments";
    }

    // Update status of an assigned ticket
    @PostMapping("/{ticketId}/status")
    public String updateTicketStatus(
            @PathVariable Long ticketId,
            @RequestParam TicketStatus status,
            @RequestParam(required = false) String resolutionNote,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        User agent = userService.getUserByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("Agent not found"));

        Ticket ticket = ticketService.getTicketById(ticketId)
                .orElseThrow(() -> new RuntimeException("Ticket not found"));

        // Verify ticket assignment
        if (!agent.getId().equals(ticket.getAssignedAgentId())) {
            throw new AccessDeniedException(
                    "You are not authorized to update this ticket");
        }

        TicketStatus previousStatus = ticket.getStatus();

        // Prevent updating the ticket with the same status again
        if (previousStatus == status) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "This ticket is already " + status
                    + ". You have already updated this status. No further update is required.");

            return "redirect:/agent/tickets";
        }

        // Prevent agents from modifying resolved or closed tickets
        if (previousStatus == TicketStatus.RESOLVED
                || previousStatus == TicketStatus.CLOSED) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Resolved or closed tickets cannot be modified by agents.");

            return "redirect:/agent/tickets";
        }

        // Agents can only move tickets to IN_PROGRESS or RESOLVED
        if (status != TicketStatus.IN_PROGRESS
                && status != TicketStatus.RESOLVED) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Agents can only change ticket status to IN_PROGRESS or RESOLVED.");

            return "redirect:/agent/tickets";
        }

        // Prevent agents from moving tickets backwards
        if (previousStatus == TicketStatus.IN_PROGRESS
                && status == TicketStatus.ASSIGNED) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "This ticket is already in progress. You cannot change its status back to ASSIGNED.");

            return "redirect:/agent/tickets";
        }

        // Keep stored resolution notes within the supported field limit.
        if (resolutionNote != null && resolutionNote.trim().length() > 2000) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Resolution note cannot exceed 2000 characters.");

            return "redirect:/agent/tickets";
        }

        // Validate resolution note
        if (status == TicketStatus.RESOLVED
                && (resolutionNote == null || resolutionNote.trim().isEmpty())) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Resolution note is required to resolve this ticket.");

            return "redirect:/agent/tickets";
        }

        // Prevent submitting a resolution note with IN_PROGRESS status
        if (status == TicketStatus.IN_PROGRESS
                && resolutionNote != null
                && !resolutionNote.trim().isEmpty()) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "You have entered a resolution note. Please change the status to RESOLVED before submitting.");

            return "redirect:/agent/tickets";
        }

        if (resolutionNote != null && !resolutionNote.trim().isEmpty()) {
            ticket.setResolutionNote(resolutionNote.trim());
        }

        ticketService.updateTicketStatus(ticketId, status, agent.getId());

        // Notify employee when ticket is resolved
        if (status == TicketStatus.RESOLVED) {

            Notification notification = new Notification();

            notification.setUserId(ticket.getCreatedBy());
            notification.setTicketId(ticketId);
            notification.setMessage(
                    "Your ticket #" + ticketId
                    + " has been resolved by support agent "
                    + agent.getFullName() + ".");

            notificationService.createNotification(notification);
        }

        ticketService.updateTicket(ticketId, ticket);

        // Save Audit Log only when status actually changes
        if (previousStatus != status) {

            AuditLog auditLog = new AuditLog();

            auditLog.setUserId(agent.getId());
            auditLog.setUserName(agent.getFullName());
            auditLog.setUserRole(agent.getRole().name());
            auditLog.setAction("TICKET_STATUS_CHANGED");
            auditLog.setEntityType("TICKET");
            auditLog.setEntityId(ticketId);

            auditLog.setDescription(
                    "Ticket #" + ticketId
                    + " status changed from "
                    + previousStatus
                    + " to "
                    + status
                    + " by Support Agent "
                    + agent.getFullName());

            auditLogService.saveLog(auditLog);
        }

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Ticket status updated successfully.");

        return "redirect:/agent/tickets";
    }
}