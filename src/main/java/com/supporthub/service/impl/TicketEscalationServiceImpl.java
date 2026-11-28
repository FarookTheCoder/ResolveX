
package com.supporthub.service.impl;

import java.time.LocalDateTime;

import org.springframework.stereotype.Service;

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
public class TicketEscalationServiceImpl implements TicketEscalationService {

    private final TicketRepository ticketRepository;
    private final NotificationService notificationService;
    private final UserService userService;

    @Override
    public void escalateTicket(Ticket ticket, String reason) {

        // Prevent duplicate escalation
        if (Boolean.TRUE.equals(ticket.getEscalated())) {
            return;
        }

        // Mark ticket as escalated
        ticket.setEscalated(true);

        // Record escalation date and time
        ticket.setEscalatedAt(LocalDateTime.now());

        // Set first escalation level
        ticket.setEscalationLevel(1);

        // Store escalation reason
        ticket.setEscalationReason(reason);

        // Save escalated ticket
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
                        + reason);

                notificationService.createNotification(notification);
            }
        }
    }
}
