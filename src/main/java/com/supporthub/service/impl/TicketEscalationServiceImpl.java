
package com.supporthub.service.impl;

import java.time.LocalDateTime;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.supporthub.entity.Notification;
import com.supporthub.entity.Ticket;
import com.supporthub.entity.User;
import com.supporthub.enums.Role;
import com.supporthub.repository.TicketRepository;
import com.supporthub.service.TicketEscalationService;
import com.supporthub.service.NotificationService;
import com.supporthub.service.UserService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class TicketEscalationServiceImpl
        implements TicketEscalationService {

    private final TicketRepository ticketRepository;
    private final NotificationService notificationService;
    private final UserService userService;

    @Override
    @Transactional
    public void escalateResponseSla(Ticket ticket, String reason) {

        if (Boolean.TRUE.equals(ticket.getResponseEscalated())) {
            return;
        }

        ticket.setResponseEscalated(true);
        updateEscalationDetails(ticket, reason);
    }

    @Override
    @Transactional
    public void escalateResolutionSla(Ticket ticket, String reason) {

        if (Boolean.TRUE.equals(ticket.getResolutionEscalated())) {
            return;
        }

        ticket.setResolutionEscalated(true);
        updateEscalationDetails(ticket, reason);
    }

    private void updateEscalationDetails(Ticket ticket, String reason) {

        ticket.setEscalated(true);
        ticket.setEscalatedAt(LocalDateTime.now());

        if (ticket.getEscalationLevel() == null) {
            ticket.setEscalationLevel(0);
        }

        ticket.setEscalationLevel(ticket.getEscalationLevel() + 1);
        ticket.setEscalationReason(reason);

        ticketRepository.save(ticket);

        // Notify all active Admins and Super Admins
        for (User user : userService.getAllUsers()) {

            if (user.isActive()
                    && (user.getRole() == Role.ADMIN
                    || user.getRole() == Role.SUPER_ADMIN)) {

                Notification notification = new Notification();

                notification.setUserId(user.getId());
                notification.setTicketId(ticket.getId());

                notification.setMessage(
                        "SLA escalation: Ticket #"
                        + ticket.getId()
                        + " - "
                        + ticket.getTitle()
                        + " has been escalated. Reason: "
                        + reason
                );

                notificationService.createNotification(notification);
            }
        }
    }
}
