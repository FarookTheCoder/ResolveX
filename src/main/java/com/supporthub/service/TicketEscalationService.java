
package com.supporthub.service;

import com.supporthub.entity.Ticket;

public interface TicketEscalationService {

    void escalateResponseSla(Ticket ticket, String reason);

    void escalateResolutionSla(Ticket ticket, String reason);
}
