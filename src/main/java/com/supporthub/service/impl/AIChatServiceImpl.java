
package com.supporthub.service.impl;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;

import com.supporthub.entity.AIChatConversation;
import com.supporthub.entity.AIChatMessage;
import com.supporthub.entity.User;
import com.supporthub.repository.AIChatConversationRepository;
import com.supporthub.repository.AIChatMessageRepository;
import com.supporthub.repository.UserRepository;
import com.supporthub.service.AIChatService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AIChatServiceImpl implements AIChatService {

    private static final int MAX_USER_MESSAGE_LENGTH = 2000;

    private static final int MAX_CONTEXT_MESSAGE_LENGTH = 1000;

    private final RestClient ollamaRestClient;

    private final AIChatConversationRepository conversationRepository;

    private final AIChatMessageRepository messageRepository;

    private final UserRepository userRepository;

    @Value("${ollama.model}")
    private String model;

    // Generate a response using Ollama.
    @Override
    public String generateResponse(String prompt) {

        Map<?, ?> response = ollamaRestClient.post()
                .uri("/api/generate")
                .body(Map.of(
                        "model", model,
                        "prompt", prompt,
                        "stream", false
                ))
                .retrieve()
                .body(Map.class);

        if (response == null || response.get("response") == null) {
            throw new IllegalStateException(
                    "No response received from Ollama");
        }

        return response.get("response").toString();
    }

    // Create a new conversation for an employee.
    @Override
    public AIChatConversation createConversation(Long userId) {

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found"));

        AIChatConversation conversation = new AIChatConversation();

        conversation.setUser(user);
        conversation.setTitle("New Chat");

        return conversationRepository.save(conversation);
    }

    // Retrieve all conversations belonging to an employee.
    @Override
    public List<AIChatConversation> getUserConversations(Long userId) {

        return conversationRepository
                .findByUser_IdOrderByUpdatedAtDesc(userId);
    }

    // Retrieve messages only if the conversation belongs to the employee.
    @Override
    public List<AIChatMessage> getConversationMessages(
            Long conversationId, Long userId) {

        AIChatConversation conversation = conversationRepository
                .findByIdAndUser_Id(conversationId, userId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Conversation not found"));

        return messageRepository
                .findByConversation_IdOrderByCreatedAtAsc(
                        conversation.getId());
    }

    // Generate and save employee and AI messages.
    @Override
    public AIChatMessage sendMessage(
            Long conversationId, Long userId, String message) {

        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException(
                    "Message cannot be empty");
        }

        if (message.length() > MAX_USER_MESSAGE_LENGTH) {
            throw new IllegalArgumentException(
                    "Message cannot exceed 2000 characters.");
        }

        AIChatConversation conversation = conversationRepository
                .findByIdAndUser_Id(conversationId, userId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Conversation not found"));

        // Retrieve only the latest 10 messages from the database.
        List<AIChatMessage> recentMessages = messageRepository
                .findTop10ByConversation_IdOrderByCreatedAtDescIdDesc(
                        conversationId);

        // Restore chronological order for the AI prompt.
        Collections.reverse(recentMessages);

        // Build the prompt using limited conversation history.
        StringBuilder prompt = new StringBuilder();

        prompt.append("""
                You are ResolveX AI, a friendly and professional assistant.

                You can answer general questions and provide IT support.

                For IT troubleshooting:
                - Give accurate and practical instructions.
                - Use clear headings.
                - Use consistently numbered steps.
                - Explain technical terms simply.
                - Ask relevant follow-up questions when necessary.

                For general questions, respond naturally and helpfully.

                If an IT issue cannot be resolved, suggest creating
                a support ticket in ResolveX.

                Avoid repeating previous instructions unnecessarily.

                Previous conversation:
                """);

        // Add recent messages in their original chronological order.
        for (AIChatMessage previousMessage : recentMessages) {

            String previousContent = previousMessage.getContent();

            if (previousContent != null
                    && previousContent.length()
                            > MAX_CONTEXT_MESSAGE_LENGTH) {

                previousContent = previousContent.substring(
                        0,
                        MAX_CONTEXT_MESSAGE_LENGTH
                ) + "...";
            }

            prompt.append("\n")
                    .append(previousMessage.getRole())
                    .append(": ")
                    .append(previousContent)
                    .append("\n");
        }

        // Add the current employee message.
        prompt.append("\nUser: ")
                .append(message)
                .append("\nAssistant:");

        // Generate the AI response.
        String aiResponse = generateResponse(prompt.toString());

        // Save the complete employee message.
        AIChatMessage userMessage = new AIChatMessage();

        userMessage.setConversation(conversation);
        userMessage.setRole("User");
        userMessage.setContent(message);

        messageRepository.save(userMessage);

        // Save the complete AI response.
        AIChatMessage assistantMessage = new AIChatMessage();

        assistantMessage.setConversation(conversation);
        assistantMessage.setRole("Assistant");
        assistantMessage.setContent(aiResponse);

        AIChatMessage savedAssistantMessage =
                messageRepository.save(assistantMessage);

        // Set the conversation title using the first message.
        if ("New Chat".equals(conversation.getTitle())) {

            String title = message.trim();

            if (title.length() > 50) {
                title = title.substring(0, 50) + "...";
            }

            conversation.setTitle(title);
        }

        conversationRepository.save(conversation);

        return savedAssistantMessage;
    }

    // Delete a conversation and its messages.
    @Override
    @Transactional
    public void deleteConversation(
            Long conversationId, Long userId) {

        AIChatConversation conversation = conversationRepository
                .findByIdAndUser_Id(conversationId, userId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Conversation not found"));

        messageRepository.deleteByConversation_Id(conversationId);

        conversationRepository.delete(conversation);
    }

    // Delete all AI chat conversations and messages belonging to an employee.
    @Override
    @Transactional
    public void clearChatHistory(Long userId) {

        List<AIChatConversation> conversations =
                conversationRepository
                        .findByUser_IdOrderByUpdatedAtDesc(userId);

        for (AIChatConversation conversation : conversations) {

            messageRepository.deleteByConversation_Id(
                    conversation.getId()
            );

            conversationRepository.delete(conversation);
        }
    }
}
