
package com.supporthub.entity;

import java.time.LocalDateTime;

import com.supporthub.enums.TicketCategory;
import com.supporthub.enums.TicketPriority;
import com.supporthub.enums.TicketStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Entity
@Table(name = "tickets")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Ticket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    private TicketCategory category;

    @Enumerated(EnumType.STRING)
    private TicketPriority priority;

    @Enumerated(EnumType.STRING)
    private TicketStatus status;

    private Long createdBy;

    private Long assignedAgentId;

    // Display-only field for the assigned agent's name
    @Transient
    private String assignedAgentName;

    private LocalDateTime dueAt;

    // SLA response and resolution tracking
    private LocalDateTime responseDueAt;

    private LocalDateTime firstResponseAt;

    private LocalDateTime resolutionDueAt;

    private Boolean slaBreached = false;

    // Tracks whether the first response SLA was breached
    private Boolean responseSlaBreached = false;

    // Tracks whether the response SLA escalation has already happened
    private Boolean responseEscalated = false;

    // Tracks whether the resolution SLA escalation has happened
    private Boolean resolutionEscalated = false;

    // Overall ticket escalation tracking
    private Boolean escalated = false;

    private LocalDateTime escalatedAt;

    private Integer escalationLevel = 0;

    @Column(columnDefinition = "TEXT")
    private String escalationReason;

    @Column(columnDefinition = "TEXT")
    private String resolutionNote;

    // Date and time when the ticket was resolved
    private LocalDateTime resolvedAt;

    // ID of the support agent who resolved the ticket
    private Long resolvedByAgentId;

    private LocalDateTime createdAt;

    @PrePersist
    public void onCreate() {

        createdAt = LocalDateTime.now();

        if (status == null) {
            status = TicketStatus.CREATED;
        }
    }
}
