
package com.supporthub.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.supporthub.entity.InternalNote;

public interface InternalNoteRepository extends JpaRepository<InternalNote, Long> {

    List<InternalNote> findByTicketIdOrderByCreatedAtAsc(Long ticketId);

}
