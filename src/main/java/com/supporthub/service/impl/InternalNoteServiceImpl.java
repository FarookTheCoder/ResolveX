
package com.supporthub.service.impl;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.supporthub.entity.InternalNote;
import com.supporthub.repository.InternalNoteRepository;
import com.supporthub.service.InternalNoteService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class InternalNoteServiceImpl implements InternalNoteService {

    private final InternalNoteRepository internalNoteRepository;

    @Override
    public InternalNote addNote(InternalNote internalNote) {
        return internalNoteRepository.save(internalNote);
    }

    @Override
    @Transactional(readOnly = true)
    public List<InternalNote> getNotesByTicket(Long ticketId) {
        return internalNoteRepository
                .findByTicketIdOrderByCreatedAtAsc(ticketId);
    }
}
