
package com.supporthub.service.impl;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.supporthub.entity.Ticket;
import com.supporthub.enums.TicketStatus;
import com.supporthub.repository.TicketRepository;
import com.supporthub.service.SLAService;
import com.supporthub.service.TicketEscalationService;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class SLAScheduler {

    private final TicketRepository ticketRepository;
    private final SLAService slaService;
    private final TicketEscalationService ticketEscalationService;

    // Tickets that are still active and require SLA monitoring
    private static final List<TicketStatus> ACTIVE_STATUSES = List.of(
            TicketStatus.CREATED,
            TicketStatus.ASSIGNED,
            TicketStatus.IN_PROGRESS,
            TicketStatus.REOPENED
    );

    // Check response SLA breaches every minute
    @Scheduled(fixedRate = 60000)
    public void checkOverdueResponseTickets() {

        LocalDateTime now = LocalDateTime.now();

        // Find tickets that have not received a first response
        List<Ticket> overdueTickets =
                ticketRepository.findByFirstResponseAtIsNullAndResponseDueAtBefore(now);

        for (Ticket ticket : overdueTickets) {

            if (!ACTIVE_STATUSES.contains(ticket.getStatus())) {
                continue;
            }

            // Record response SLA breach
            slaService.checkResponseBreach(ticket);
        }

        // Find active tickets with a response SLA breach
        List<Ticket> breachedTickets =
                ticketRepository.findByResponseSlaBreachedTrueAndStatusIn(
                        ACTIVE_STATUSES
                );

        for (Ticket ticket : breachedTickets) {

            // Escalate response SLA independently
            ticketEscalationService.escalateResponseSla(
                    ticket,
                    "First response SLA breached. Support agent did not respond within the specified time."
            );
        }
    }

    // Check resolution SLA breaches every minute
    @Scheduled(fixedRate = 60000)
    public void checkOverdueResolutionTickets() {

        List<Ticket> overdueTickets =
                ticketRepository.findByStatusInAndResolutionDueAtBefore(
                        ACTIVE_STATUSES,
                        LocalDateTime.now()
                );

        for (Ticket ticket : overdueTickets) {

            // Record resolution SLA breach
            if (!Boolean.TRUE.equals(ticket.getSlaBreached())) {

                ticket.setSlaBreached(true);
                ticketRepository.save(ticket);
            }

            // Escalate resolution SLA independently
            ticketEscalationService.escalateResolutionSla(
                    ticket,
                    "Resolution SLA breached. Support agent did not resolve the ticket within the specified time."
            );
        }
    }
}
