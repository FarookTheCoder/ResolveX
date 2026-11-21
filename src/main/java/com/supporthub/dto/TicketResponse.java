package com.supporthub.dto;

import java.time.LocalDateTime;

import com.supporthub.enums.TicketCategory;
import com.supporthub.enums.TicketPriority;
import com.supporthub.enums.TicketStatus;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TicketResponse {

    private Long id;
    private String title;
    private String description;
    private TicketCategory category;
    private TicketPriority priority;
    private TicketStatus status;
    private Long createdBy;
    private Long assignedAgentId;
    private LocalDateTime createdAt;
    private LocalDateTime dueAt;
    private String resolutionNote;
}