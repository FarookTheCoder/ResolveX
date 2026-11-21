package com.supporthub.service;

import java.util.List;
import com.supporthub.entity.TicketComment;

public interface TicketCommentService {

    TicketComment addComment(TicketComment comment);

    List<TicketComment> getCommentsByTicket(Long ticketId);

    List<TicketComment> getAllComments();
}