
package com.supporthub.service;

import java.util.List;

import com.supporthub.entity.InternalNote;

public interface InternalNoteService {

    InternalNote addNote(InternalNote internalNote);

    List<InternalNote> getNotesByTicket(Long ticketId);

}
