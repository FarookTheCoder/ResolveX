
package com.supporthub.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import com.supporthub.entity.TicketHistory;

public interface TicketHistoryRepository
        extends JpaRepository<TicketHistory, Long> {

    // Retrieve ticket history in chronological order
    List<TicketHistory> findByTicketIdOrderByChangedAtAsc(Long ticketId);
}
