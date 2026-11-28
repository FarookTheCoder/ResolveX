
package com.supporthub.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.supporthub.entity.AIChatConversation;

public interface AIChatConversationRepository
        extends JpaRepository<AIChatConversation, Long> {

    // Find all conversations belonging to an employee.
    List<AIChatConversation> findByUser_IdOrderByUpdatedAtDesc(
            Long userId);

    // Find a conversation only if it belongs to the given employee.
    Optional<AIChatConversation> findByIdAndUser_Id(
            Long conversationId, Long userId);
}
