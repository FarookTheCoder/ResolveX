package com.supporthub.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.supporthub.entity.TicketComment;

public interface TicketCommentRepository
        extends JpaRepository<TicketComment, Long> {

    List<TicketComment> findByTicketIdOrderByCreatedAtAscIdAsc(Long ticketId);
}