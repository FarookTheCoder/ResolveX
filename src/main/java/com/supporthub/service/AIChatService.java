
package com.supporthub.service;

import java.util.List;

import com.supporthub.entity.AIChatConversation;
import com.supporthub.entity.AIChatMessage;

public interface AIChatService {

    // Existing AI response generation method.
    String generateResponse(String prompt);

    // Create a new conversation for an employee.
    AIChatConversation createConversation(Long userId);

    // Retrieve all conversations belonging to an employee.
    List<AIChatConversation> getUserConversations(Long userId);

    // Retrieve messages from a specific conversation.
    List<AIChatMessage> getConversationMessages(
            Long conversationId, Long userId);

    // Send a message and save both user and AI responses.
    AIChatMessage sendMessage(
            Long conversationId, Long userId, String message);

    // Delete a conversation and its messages.
    void deleteConversation(Long conversationId, Long userId);
 // Deletes all AI chat conversations and their messages belonging to a specific employee
    void clearChatHistory(Long userId);
}
