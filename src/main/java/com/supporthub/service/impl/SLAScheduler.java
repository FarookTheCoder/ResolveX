
package com.supporthub.service.impl;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.supporthub.entity.Ticket;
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

    // Check for response SLA breaches every minute
    @Scheduled(fixedRate = 60000)
    public void checkOverdueResponseTickets() {

        List<Ticket> overdueTickets =
                ticketRepository.findByFirstResponseAtIsNullAndResponseDueAtBefore(
                        LocalDateTime.now());

        for (Ticket ticket : overdueTickets) {

            // Do not escalate tickets that are already resolved
            if (ticket.getResolvedAt() != null) {
                continue;
            }

            // Check and record response SLA breach
            slaService.checkResponseBreach(ticket);

            // Automatically escalate when response SLA is breached
            if (Boolean.TRUE.equals(ticket.getResponseSlaBreached())) {

                ticketEscalationService.escalateTicket(
                        ticket,
                        "First response SLA breached. Support agent did not respond within the specified time."
                );
            }
        }
    }

    // Check for resolution SLA breaches every minute
    @Scheduled(fixedRate = 60000)
    public void checkOverdueResolutionTickets() {

        List<Ticket> overdueTickets =
                ticketRepository.findByResolvedAtIsNullAndResolutionDueAtBefore(
                        LocalDateTime.now());

        for (Ticket ticket : overdueTickets) {

            // Record resolution SLA breach
            if (!Boolean.TRUE.equals(ticket.getSlaBreached())) {

                ticket.setSlaBreached(true);

                ticketRepository.save(ticket);
            }

            // Automatically escalate when resolution SLA is breached
            ticketEscalationService.escalateTicket(
                    ticket,
                    "Resolution SLA breached. Support agent did not resolve the ticket within the specified time."
            );
        }
    }
}
