package com.supporthub.service;

import com.supporthub.entity.Ticket;

public interface SLAService {

    void calculateDeadlines(Ticket ticket);

    void recordFirstResponse(Ticket ticket);

    void checkResolutionBreach(Ticket ticket);

    void checkResponseBreach(Ticket ticket);

    // Start a new resolution SLA cycle when a ticket is reopened
    void restartResolutionSLA(Ticket ticket);

}