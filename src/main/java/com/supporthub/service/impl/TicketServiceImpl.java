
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
import com.supporthub.enums.TicketStatus;
import com.supporthub.repository.TicketRepository;
import com.supporthub.repository.UserRepository;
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

    // Create and save a new ticket
    @Override
    public Ticket createTicket(Ticket ticket) {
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

    // Update editable ticket details without changing status or resolution date
    @Override
    public Ticket updateTicket(Long id, Ticket updatedTicket) {

        Ticket existingTicket = ticketRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Ticket not found"));

        existingTicket.setTitle(updatedTicket.getTitle());
        existingTicket.setDescription(updatedTicket.getDescription());
        existingTicket.setCategory(updatedTicket.getCategory());
        existingTicket.setPriority(updatedTicket.getPriority());
        existingTicket.setResolutionNote(updatedTicket.getResolutionNote());

        return ticketRepository.save(existingTicket);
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

        // Find the existing ticket
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new RuntimeException("Ticket not found"));

        // Store the previous status
        TicketStatus oldStatus = ticket.getStatus();

        // Record resolution details when a ticket is newly resolved
        if (newStatus == TicketStatus.RESOLVED
                && oldStatus != TicketStatus.RESOLVED) {

            ticket.setResolvedAt(LocalDateTime.now());

            // Identify the user who performed the resolution
            User resolver = userRepository.findById(changedBy)
                    .orElseThrow(() -> new RuntimeException("User not found"));

            // Store the ID only when the resolver is a Support Agent
            if (resolver.getRole() == Role.SUPPORT_AGENT) {
                ticket.setResolvedByAgentId(resolver.getId());
            }
        }

        // Update the ticket status
        ticket.setStatus(newStatus);

        // Save the updated ticket
        Ticket updatedTicket = ticketRepository.save(ticket);

        // Create history only when the status actually changes
        if (oldStatus != newStatus) {

            TicketHistory history = new TicketHistory();

            history.setTicketId(ticketId);
            history.setOldStatus(oldStatus);
            history.setNewStatus(newStatus);
            history.setChangedBy(changedBy);
            history.setChangedAt(LocalDateTime.now());

            // Save the ticket status history
            ticketHistoryService.saveHistory(history);
        }

        return updatedTicket;
    }

    // Retrieve all tickets assigned to a particular Support Agent
    @Override
    public List<Ticket> getTicketsByAgent(Long agentId) {
        return ticketRepository.findByAssignedAgentId(agentId);
    }

    // Assign a ticket to an active Support Agent
    @Override
    public Ticket assignTicketToAgent(
            Long ticketId, Long agentId, Long changedBy) {

        // Find the ticket
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new RuntimeException("Ticket not found"));

        // Find the selected Support Agent
        User agent = userRepository.findById(agentId)
                .orElseThrow(() -> new RuntimeException("Support Agent not found"));

        // Verify that the selected user has the SUPPORT_AGENT role
        if (agent.getRole() != Role.SUPPORT_AGENT) {
            throw new RuntimeException("Selected user is not a Support Agent");
        }

        // Prevent assignment to inactive Support Agents
        if (!agent.isActive()) {
            throw new RuntimeException(
                    "Cannot assign ticket to an inactive Support Agent");
        }

        // Store the previous status
        TicketStatus oldStatus = ticket.getStatus();

        // Assign the ticket and update its status
        ticket.setAssignedAgentId(agentId);
        ticket.setStatus(TicketStatus.ASSIGNED);

        // Save the assigned ticket
        Ticket updatedTicket = ticketRepository.save(ticket);

        // Save history only when the ticket status actually changes
        if (oldStatus != TicketStatus.ASSIGNED) {

            TicketHistory history = new TicketHistory();

            history.setTicketId(ticketId);
            history.setOldStatus(oldStatus);
            history.setNewStatus(TicketStatus.ASSIGNED);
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

        // Find the requested ticket
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new RuntimeException("Ticket not found"));

        // Verify that the ticket belongs to the logged-in employee
        if (!ticket.getCreatedBy().equals(employeeId)) {
            throw new AccessDeniedException(
                    "You are not allowed to reopen this ticket");
        }

        // Only CLOSED tickets can be reopened
        if (ticket.getStatus() != TicketStatus.CLOSED) {
            throw new IllegalStateException(
                    "Only closed tickets can be reopened");
        }

        // Store the previous status
        TicketStatus oldStatus = ticket.getStatus();

        // Change the status to REOPENED
        ticket.setStatus(TicketStatus.REOPENED);

        // Remove the previous Support Agent assignment
        ticket.setAssignedAgentId(null);

        // Preserve resolvedAt and resolvedByAgentId as historical information

        // Save the reopened ticket
        Ticket updatedTicket = ticketRepository.save(ticket);

        // Record the reopening activity in ticket history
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
}
