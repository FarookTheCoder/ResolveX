
package com.supporthub.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.supporthub.entity.AIChatConversation;
import com.supporthub.entity.AIChatMessage;
import com.supporthub.entity.User;
import com.supporthub.repository.UserRepository;
import com.supporthub.service.AIChatService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AIChatController {

	private final AIChatService aiChatService;

	private final UserRepository userRepository;

	// Create a new conversation.
	@PostMapping("/conversations")
	public ResponseEntity<?> createConversation(
			Authentication authentication) {

		Long userId = getLoggedInUserId(authentication);

		AIChatConversation conversation =
				aiChatService.createConversation(userId);

		return ResponseEntity.status(HttpStatus.CREATED)
				.body(Map.of(
						"id", conversation.getId(),
						"title", conversation.getTitle()
						));
	}

	// Retrieve all conversations of the logged-in employee.
	@GetMapping("/conversations")
	public ResponseEntity<?> getConversations(
			Authentication authentication) {

		Long userId = getLoggedInUserId(authentication);

		List<AIChatConversation> conversations =
				aiChatService.getUserConversations(userId);

		List<Map<String, Object>> result = conversations.stream()
				.map(conversation -> Map.<String, Object>of(
						"id", conversation.getId(),
						"title", conversation.getTitle(),
						"createdAt", conversation.getCreatedAt(),
						"updatedAt", conversation.getUpdatedAt()
						))
				.toList();

		return ResponseEntity.ok(result);
	}

	// Retrieve messages from a selected conversation.
	@GetMapping("/conversations/{conversationId}/messages")
	public ResponseEntity<?> getMessages(
			@PathVariable Long conversationId,
			Authentication authentication) {

		Long userId = getLoggedInUserId(authentication);

		List<AIChatMessage> messages =
				aiChatService.getConversationMessages(
						conversationId, userId);

		List<Map<String, Object>> result = messages.stream()
				.map(message -> Map.<String, Object>of(
						"id", message.getId(),
						"role", message.getRole(),
						"content", message.getContent(),
						"createdAt", message.getCreatedAt()
						))
				.toList();

		return ResponseEntity.ok(result);
	}

	// Send a message in an existing conversation.
	@PostMapping("/conversations/{conversationId}/messages")
	public ResponseEntity<?> sendMessage(
			@PathVariable Long conversationId,
			@RequestBody Map<String, String> request,
			Authentication authentication) {

		String message = request.get("message");

		if (message == null || message.isBlank()) {
			return ResponseEntity.badRequest()
					.body(Map.of("error", "Please enter a question."));
		}

        if (message.length() > 2000) {
            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "error",
                            "Your message cannot exceed 2000 characters."));
        }

		Long userId = getLoggedInUserId(authentication);

		AIChatMessage aiMessage =
				aiChatService.sendMessage(
						conversationId, userId, message);

		return ResponseEntity.ok(
				Map.of(
						"response", aiMessage.getContent(),
						"messageId", aiMessage.getId()
						)
				);
	}

    // Delete one conversation belonging to the logged-in employee.
    @DeleteMapping("/conversations/{conversationId}")
    public ResponseEntity<?> deleteConversation(
            @PathVariable Long conversationId,
            Authentication authentication) {

        Long userId = getLoggedInUserId(authentication);

        aiChatService.deleteConversation(conversationId, userId);

        return ResponseEntity.ok(
                Map.of("message", "Conversation deleted successfully.")
        );
    }


	// Deletes all AI chat history belonging to the logged-in employee
	@DeleteMapping("/conversations")
	public ResponseEntity<?> clearChatHistory(Authentication authentication) {

		Long userId = getLoggedInUserId(authentication);

		aiChatService.clearChatHistory(userId);

		return ResponseEntity.ok(
				Map.of("message", "All chat history cleared successfully.")
				);
	}

	// Retrieve the database ID of the authenticated employee.
	private Long getLoggedInUserId(Authentication authentication) {

		String email = authentication.getName();

		User user = userRepository.findByEmail(email)
				.orElseThrow(() ->
				new IllegalArgumentException(
						"Logged-in user not found"));

		return user.getId();
	}
}
