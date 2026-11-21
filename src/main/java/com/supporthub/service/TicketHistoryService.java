package com.supporthub.service;

import java.util.List;
import com.supporthub.entity.TicketHistory;

public interface TicketHistoryService {

    TicketHistory saveHistory(TicketHistory history);

    List<TicketHistory> getHistoryByTicket(Long ticketId);

    List<TicketHistory> getAllHistory();
}