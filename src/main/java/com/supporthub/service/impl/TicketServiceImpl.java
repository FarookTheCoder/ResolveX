
package com.supporthub.service.impl;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.security.access.AccessDeniedException;

import com.supporthub.entity.Ticket;
import com.supporthub.entity.TicketHistory;
import com.supporthub.entity.User;
import com.supporthub.enums.Role;
import com.supporthub.enums.TicketPriority;
import com.supporthub.enums.TicketStatus;
import com.supporthub.repository.TicketRepository;
import com.supporthub.repository.UserRepository;
import com.supporthub.service.SLAService;
import com.supporthub.service.TicketHistoryService;
import com.supporthub.service.TicketService;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class TicketServiceImpl implements TicketService {

    private final TicketRepository ticketRepository;
    private final TicketHistoryService ticketHistoryService;
    private final UserRepository userRepository;
    private final SLAService slaService;

    // Create and save a new ticket
    @Override
    public Ticket createTicket(Ticket ticket) {

        slaService.calculateDeadlines(ticket);

        return ticketRepository.save(ticket);
    }

    // Find a ticket using its ID
    @Override
    public Optional<Ticket> getTicketById(Long id) {
        return ticketRepository.findById(id);
    }

    // Retrieve all tickets
    @Override
    public List<Ticket> getAllTickets() {
        return ticketRepository.findAll();
    }

    // Retrieve tickets created by a particular employee
    @Override
    public List<Ticket> getTicketsByUser(Long userId) {
        return ticketRepository.findByCreatedBy(userId);
    }

    // Update editable ticket details and recalculate SLA when priority changes
    @Override
    public Ticket updateTicket(Long id, Ticket updatedTicket) {

        Ticket existingTicket = ticketRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Ticket not found"));

        TicketPriority oldPriority = existingTicket.getPriority();

        existingTicket.setTitle(updatedTicket.getTitle());
        existingTicket.setDescription(updatedTicket.getDescription());
        existingTicket.setCategory(updatedTicket.getCategory());
        existingTicket.setPriority(updatedTicket.getPriority());
        existingTicket.setResolutionNote(updatedTicket.getResolutionNote());

        if (oldPriority != updatedTicket.getPriority()
                && isActiveForSLA(existingTicket.getStatus())) {

            slaService.calculateDeadlines(existingTicket);
        }

        return ticketRepository.save(existingTicket);
    }

    // Update ticket priority and recalculate SLA deadlines
    @Override
    public Ticket updateTicketPriority(
            Long ticketId, TicketPriority newPriority) {

        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new RuntimeException("Ticket not found"));

        TicketPriority oldPriority = ticket.getPriority();

        if (oldPriority == newPriority) {
            return ticket;
        }

        ticket.setPriority(newPriority);

        if (isActiveForSLA(ticket.getStatus())) {
            slaService.calculateDeadlines(ticket);
        }

        return ticketRepository.save(ticket);
    }

    // Delete a ticket using its ID
    @Override
    public void deleteTicket(Long id) {
        ticketRepository.deleteById(id);
    }

    // Update ticket status and maintain resolution information and status history
    @Override
    @Transactional
    public Ticket updateTicketStatus(
            Long ticketId, TicketStatus newStatus, Long changedBy) {

        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new RuntimeException("Ticket not found"));

        TicketStatus oldStatus = ticket.getStatus();

        if (!isValidStatusTransition(oldStatus, newStatus)) {

            throw new IllegalStateException(
                    "Invalid ticket status transition from "
                    + oldStatus + " to " + newStatus);
        }

        if (newStatus == TicketStatus.RESOLVED) {

            ticket.setResolvedAt(LocalDateTime.now());

            User resolver = userRepository.findById(changedBy)
                    .orElseThrow(() -> new RuntimeException("User not found"));

            if (resolver.getRole() == Role.SUPPORT_AGENT) {
                ticket.setResolvedByAgentId(resolver.getId());
            }

            slaService.checkResolutionBreach(ticket);
        }

        ticket.setStatus(newStatus);

        Ticket updatedTicket = ticketRepository.save(ticket);

        if (oldStatus != newStatus) {

            TicketHistory history = new TicketHistory();

            history.setTicketId(ticketId);
            history.setOldStatus(oldStatus);
            history.setNewStatus(newStatus);
            history.setChangedBy(changedBy);
            history.setChangedAt(LocalDateTime.now());

            ticketHistoryService.saveHistory(history);
        }

        return updatedTicket;
    }

    // Validate permitted ticket status transitions
    private boolean isValidStatusTransition(
            TicketStatus oldStatus, TicketStatus newStatus) {

        if (oldStatus == null || newStatus == null) {
            return false;
        }

        return (oldStatus == TicketStatus.ASSIGNED
                    && newStatus == TicketStatus.IN_PROGRESS)

                || (oldStatus == TicketStatus.IN_PROGRESS
                    && newStatus == TicketStatus.RESOLVED)

                || (oldStatus == TicketStatus.RESOLVED
                    && newStatus == TicketStatus.CLOSED);
    }

    // Retrieve all tickets assigned to a particular Support Agent
    @Override
    public List<Ticket> getTicketsByAgent(Long agentId) {
        return ticketRepository.findByAssignedAgentId(agentId);
    }

    // Assign or reassign a ticket to an active Support Agent
    @Override
    public Ticket assignTicketToAgent(
            Long ticketId, Long agentId, Long changedBy) {

        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new RuntimeException("Ticket not found"));

        // Prevent assignment of resolved or closed tickets
        if (ticket.getStatus() == TicketStatus.RESOLVED
                || ticket.getStatus() == TicketStatus.CLOSED) {

            throw new IllegalStateException(
                    "Resolved or closed tickets cannot be assigned.");
        }

        User agent = userRepository.findById(agentId)
                .orElseThrow(() -> new RuntimeException("Support Agent not found"));

        if (agent.getRole() != Role.SUPPORT_AGENT) {
            throw new RuntimeException("Selected user is not a Support Agent");
        }

        if (!agent.isActive()) {
            throw new RuntimeException(
                    "Cannot assign ticket to an inactive Support Agent");
        }

        TicketStatus oldStatus = ticket.getStatus();

        // Change status only when assigning a new or reopened ticket
        if (oldStatus == TicketStatus.CREATED
                || oldStatus == TicketStatus.REOPENED) {

            ticket.setStatus(TicketStatus.ASSIGNED);
        }

        // Update the assigned agent without moving an in-progress
        // ticket backwards to ASSIGNED
        ticket.setAssignedAgentId(agentId);

        Ticket updatedTicket = ticketRepository.save(ticket);

        // Record history only when the ticket status changes
        if (oldStatus != ticket.getStatus()) {

            TicketHistory history = new TicketHistory();

            history.setTicketId(ticketId);
            history.setOldStatus(oldStatus);
            history.setNewStatus(ticket.getStatus());
            history.setChangedBy(changedBy);
            history.setChangedAt(LocalDateTime.now());

            ticketHistoryService.saveHistory(history);
        }

        return updatedTicket;
    }

    // Allow an employee to reopen only their own closed ticket
    @Override
    @Transactional
    public Ticket reopenClosedTicket(Long ticketId, Long employeeId) {

        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new RuntimeException("Ticket not found"));

        if (!ticket.getCreatedBy().equals(employeeId)) {
            throw new AccessDeniedException(
                    "You are not allowed to reopen this ticket");
        }

        if (ticket.getStatus() != TicketStatus.CLOSED) {
            throw new IllegalStateException(
                    "Only closed tickets can be reopened");
        }

        TicketStatus oldStatus = ticket.getStatus();

        ticket.setStatus(TicketStatus.REOPENED);

        slaService.restartResolutionSLA(ticket);

        ticket.setAssignedAgentId(null);

        Ticket updatedTicket = ticketRepository.save(ticket);

        TicketHistory history = new TicketHistory();

        history.setTicketId(ticketId);
        history.setOldStatus(oldStatus);
        history.setNewStatus(TicketStatus.REOPENED);
        history.setChangedBy(employeeId);
        history.setChangedAt(LocalDateTime.now());

        ticketHistoryService.saveHistory(history);

        return updatedTicket;
    }

    // Count all tickets resolved by a Support Agent
    @Override
    public long countResolvedTicketsByAgent(Long agentId) {
        return ticketRepository
                .countByResolvedByAgentIdIsNotNullAndResolvedByAgentId(agentId);
    }

    // Retrieve resolved-ticket history, newest first
    @Override
    public List<Ticket> getResolvedTicketsByAgent(Long agentId) {
        return ticketRepository
                .findByResolvedByAgentIdIsNotNullAndResolvedByAgentIdOrderByResolvedAtDesc(
                        agentId);
    }

    // Check whether a ticket is active for SLA calculations
    private boolean isActiveForSLA(TicketStatus status) {

        return status == TicketStatus.CREATED
                || status == TicketStatus.ASSIGNED
                || status == TicketStatus.IN_PROGRESS
                || status == TicketStatus.REOPENED;
    }
}
