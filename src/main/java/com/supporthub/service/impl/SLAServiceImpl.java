
package com.supporthub.service.impl;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.supporthub.entity.Ticket;
import com.supporthub.enums.TicketPriority;
import com.supporthub.repository.TicketRepository;
import com.supporthub.service.SLAService;
import com.supporthub.service.TicketEscalationService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class SLAServiceImpl implements SLAService {

    private final TicketRepository ticketRepository;

    private final Map<TicketPriority, Map<String, Duration>> slaTargets;

    private final TicketEscalationService ticketEscalationService;

    @Override
    public void calculateDeadlines(Ticket ticket) {

        LocalDateTime createdAt = LocalDateTime.now();

        Map<String, Duration> targets = slaTargets.get(ticket.getPriority());

        if (targets == null) {
            throw new IllegalArgumentException(
                    "SLA targets not configured for priority: "
                    + ticket.getPriority());
        }

        ticket.setResponseDueAt(
                createdAt.plus(targets.get("response")));

        ticket.setResolutionDueAt(
                createdAt.plus(targets.get("resolution")));

        // Reset resolution SLA for the recalculated deadline
        ticket.setSlaBreached(false);
        ticket.setResolutionEscalated(false);

        // Reset response SLA only if first response is pending
        if (ticket.getFirstResponseAt() == null) {

            ticket.setResponseSlaBreached(false);
            ticket.setResponseEscalated(false);
        }

        boolean responseEscalated =
                Boolean.TRUE.equals(ticket.getResponseEscalated());

        ticket.setEscalated(responseEscalated);

        // Preserve existing response escalation details
        if (!responseEscalated) {

            ticket.setEscalatedAt(null);
            ticket.setEscalationLevel(0);
            ticket.setEscalationReason(null);
        }
    }

    @Override
    public void recordFirstResponse(Ticket ticket) {

        if (ticket.getFirstResponseAt() != null) {
            return;
        }

        LocalDateTime responseTime = LocalDateTime.now();

        ticket.setFirstResponseAt(responseTime);

        boolean responseBreached =
                ticket.getResponseDueAt() != null
                && responseTime.isAfter(ticket.getResponseDueAt());

        if (responseBreached) {

            ticket.setResponseSlaBreached(true);

            ticketRepository.save(ticket);

            // Escalate immediately instead of waiting for the scheduler
            ticketEscalationService.escalateResponseSla(
                    ticket,
                    "Response SLA breached. The first public response was submitted after the specified deadline."
            );

        } else {

            ticketRepository.save(ticket);
        }
    }

    @Override
    public void checkResolutionBreach(Ticket ticket) {

        if (ticket.getResolutionDueAt() != null
                && ticket.getResolvedAt() != null
                && ticket.getResolvedAt().isAfter(ticket.getResolutionDueAt())) {

            ticket.setSlaBreached(true);

            ticketRepository.save(ticket);

            ticketEscalationService.escalateResolutionSla(
                    ticket,
                    "Resolution SLA breached. Support agent resolved the ticket after the specified deadline."
            );
        }
    }

    @Override
    public void checkResponseBreach(Ticket ticket) {

        if (!Boolean.TRUE.equals(ticket.getResponseSlaBreached())
                && ticket.getFirstResponseAt() == null
                && ticket.getResponseDueAt() != null
                && LocalDateTime.now().isAfter(ticket.getResponseDueAt())) {

            ticket.setResponseSlaBreached(true);

            ticketRepository.save(ticket);
        }
    }

    @Override
    public void restartResolutionSLA(Ticket ticket) {

        Map<String, Duration> targets = slaTargets.get(ticket.getPriority());

        if (targets == null) {
            throw new IllegalArgumentException(
                    "SLA targets not configured for priority: "
                    + ticket.getPriority());
        }

        LocalDateTime currentTime = LocalDateTime.now();

        // Start a fresh resolution deadline for the reopened ticket
        ticket.setResolutionDueAt(
                currentTime.plus(targets.get("resolution")));

        // Reset resolution SLA for the new cycle
        ticket.setSlaBreached(false);
        ticket.setResolutionEscalated(false);

        // Preserve response escalation from the original ticket cycle
        boolean responseEscalated =
                Boolean.TRUE.equals(ticket.getResponseEscalated());

        ticket.setEscalated(responseEscalated);

        // Clear overall escalation information only when no
        // response escalation remains
        if (!responseEscalated) {

            ticket.setEscalatedAt(null);
            ticket.setEscalationLevel(0);
            ticket.setEscalationReason(null);
        }
    }
}
