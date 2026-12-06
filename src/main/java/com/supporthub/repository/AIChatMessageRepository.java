
package com.supporthub.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.supporthub.entity.AIChatMessage;

public interface AIChatMessageRepository
        extends JpaRepository<AIChatMessage, Long> {

    // Retrieve all messages in a conversation, oldest first.
    List<AIChatMessage> findByConversation_IdOrderByCreatedAtAsc(
            Long conversationId);

    // Retrieve only the latest 10 messages for AI context.
    List<AIChatMessage> findTop10ByConversation_IdOrderByCreatedAtDescIdDesc(
            Long conversationId);

    // Delete all messages belonging to a conversation.
    void deleteByConversation_Id(Long conversationId);
}
