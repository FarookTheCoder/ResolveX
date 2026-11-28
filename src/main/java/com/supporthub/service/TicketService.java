
package com.supporthub.service;

import java.util.List;
import java.util.Optional;

import com.supporthub.entity.Ticket;
import com.supporthub.enums.TicketStatus;
import com.supporthub.enums.TicketPriority;

public interface TicketService {

    Ticket createTicket(Ticket ticket);

    Optional<Ticket> getTicketById(Long id);

    List<Ticket> getAllTickets();

    List<Ticket> getTicketsByUser(Long userId);

    Ticket updateTicket(Long id, Ticket ticket);

    // Update ticket priority and recalculate SLA deadlines
    Ticket updateTicketPriority(Long ticketId, TicketPriority priority);

    void deleteTicket(Long id);

    Ticket updateTicketStatus(
            Long ticketId, TicketStatus newStatus, Long changedBy);

    List<Ticket> getTicketsByAgent(Long agentId);

    Ticket assignTicketToAgent(
            Long ticketId, Long agentId, Long changedBy);

    Ticket reopenClosedTicket(Long ticketId, Long employeeId);

    // Get lifetime resolved-ticket count for a support agent
    long countResolvedTicketsByAgent(Long agentId);

    // Get resolved-ticket history for a support agent
    List<Ticket> getResolvedTicketsByAgent(Long agentId);
}
