
package com.supporthub.service;

import com.supporthub.entity.Ticket;

public interface TicketEscalationService {

    void escalateTicket(Ticket ticket, String reason);

}
