package com.supporthub.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.supporthub.entity.Ticket;
import com.supporthub.enums.TicketStatus;

public interface TicketRepository extends JpaRepository<Ticket, Long> {

    // Employee ticket queries
    List<Ticket> findByCreatedBy(Long createdBy);

    long countByCreatedBy(Long createdBy);

    long countByCreatedByAndStatus(Long createdBy, TicketStatus status);

    long countByCreatedByAndStatusIn(
            Long createdBy, List<TicketStatus> statuses);

    // Support Agent ticket queries
    List<Ticket> findByAssignedAgentId(Long assignedAgentId);

    long countByAssignedAgentId(Long assignedAgentId);

    long countByAssignedAgentIdAndStatus(
            Long assignedAgentId, TicketStatus status);

    long countByAssignedAgentIdAndStatusIn(
            Long assignedAgentId, List<TicketStatus> statuses);

    // Lifetime resolved-ticket count for an agent
    long countByResolvedByAgentIdIsNotNullAndResolvedByAgentId(
            Long resolvedByAgentId);

    // Resolved-ticket history, newest first
    List<Ticket> findByResolvedByAgentIdIsNotNullAndResolvedByAgentIdOrderByResolvedAtDesc(
            Long resolvedByAgentId);

    // Admin dashboard
    long countByStatus(TicketStatus status);

    long countByStatusIn(List<TicketStatus> statuses);

    // SLA response breach queries
    List<Ticket> findByFirstResponseAtIsNullAndResponseDueAtBefore(
            LocalDateTime currentTime);

    // SLA resolution breach queries
    List<Ticket> findByResolvedAtIsNullAndResolutionDueAtBefore(
            LocalDateTime currentTime);

    // Unresolved escalated tickets, newest escalation first
    List<Ticket> findByEscalatedTrueAndResolvedAtIsNullOrderByEscalatedAtDesc();

    // Count unresolved escalated tickets
    long countByEscalatedTrueAndResolvedAtIsNull();
}