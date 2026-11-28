package com.supporthub.service.impl;

import java.time.LocalDateTime;
import java.time.Duration;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.supporthub.entity.Ticket;
import com.supporthub.enums.TicketPriority;
import com.supporthub.repository.TicketRepository;
import com.supporthub.service.SLAService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class SLAServiceImpl implements SLAService {

    private final TicketRepository ticketRepository;

    private final Map<TicketPriority, Map<String, Duration>> slaTargets;

    @Override
    public void calculateDeadlines(Ticket ticket) {

        LocalDateTime createdAt = LocalDateTime.now();

        Map<String, Duration> targets = slaTargets.get(ticket.getPriority());

        if (targets == null) {
            throw new IllegalArgumentException("SLA targets not configured for priority: "
                    + ticket.getPriority());
        }

        ticket.setResponseDueAt(createdAt.plus(targets.get("response")));
        ticket.setResolutionDueAt(createdAt.plus(targets.get("resolution")));
        ticket.setSlaBreached(false);
    }

    @Override
    public void recordFirstResponse(Ticket ticket) {

        if (ticket.getFirstResponseAt() == null) {

            ticket.setFirstResponseAt(LocalDateTime.now());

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
        }
    }
    
    @Override
    public void checkResponseBreach(Ticket ticket) {

        // Mark the response SLA as breached only once
        if (!Boolean.TRUE.equals(ticket.getResponseSlaBreached())
                && ticket.getFirstResponseAt() == null
                && ticket.getResponseDueAt() != null
                && LocalDateTime.now().isAfter(ticket.getResponseDueAt())) {

            ticket.setResponseSlaBreached(true);

            ticketRepository.save(ticket);
        }
    }
}