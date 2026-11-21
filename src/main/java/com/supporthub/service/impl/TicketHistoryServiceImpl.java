
package com.supporthub.service.impl;

import java.util.List;

import org.springframework.stereotype.Service;

import com.supporthub.entity.TicketHistory;
import com.supporthub.repository.TicketHistoryRepository;
import com.supporthub.service.TicketHistoryService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class TicketHistoryServiceImpl implements TicketHistoryService {

    private final TicketHistoryRepository historyRepository;

    @Override
    public TicketHistory saveHistory(TicketHistory history) {
        return historyRepository.save(history);
    }

    @Override
    public List<TicketHistory> getHistoryByTicket(Long ticketId) {
        return historyRepository.findByTicketIdOrderByChangedAtAsc(ticketId);
    }

    @Override
    public List<TicketHistory> getAllHistory() {
        return historyRepository.findAll();
    }
}
