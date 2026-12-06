package com.supporthub.service.impl;

import java.util.List;

import org.springframework.stereotype.Service;

import com.supporthub.entity.TicketComment;
import com.supporthub.repository.TicketCommentRepository;
import com.supporthub.service.TicketCommentService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class TicketCommentServiceImpl implements TicketCommentService {

    private final TicketCommentRepository commentRepository;

    @Override
    public TicketComment addComment(TicketComment comment) {
        return commentRepository.save(comment);
    }

    @Override
    public List<TicketComment> getCommentsByTicket(Long ticketId) {
        return commentRepository.findByTicketIdOrderByCreatedAtAscIdAsc(ticketId);
    }

    @Override
    public List<TicketComment> getAllComments() {
        return commentRepository.findAll();
    }
}