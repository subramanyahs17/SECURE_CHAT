package com.securechat.controller;

import com.securechat.dto.MessageDTO;
import com.securechat.dto.SendMessageRequest;
import com.securechat.entity.Conversation;
import com.securechat.service.MessageService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST Controller for managing chat conversations and historical encrypted message retrieval.
 */
@RestController
@RequestMapping("/api/chat")
@CrossOrigin(origins = "*")
public class ChatController {

    private final MessageService messageService;

    public ChatController(MessageService messageService) {
        this.messageService = messageService;
    }

    /**
     * Get or create a 1-to-1 conversation between user 1 and user 2.
     * GET /api/chat/conversation?userOneId=1&userTwoId=2
     */
    @GetMapping("/conversation")
    public ResponseEntity<Long> getOrCreateConversation(@RequestParam Long userOneId, @RequestParam Long userTwoId) {
        Conversation conversation = messageService.getOrCreateConversation(userOneId, userTwoId);
        return ResponseEntity.ok(conversation.getId());
    }

    /**
     * Get all decrypted messages in a conversation.
     * GET /api/chat/messages/{conversationId}
     */
    @GetMapping("/messages/{conversationId}")
    public ResponseEntity<List<MessageDTO>> getMessages(@PathVariable Long conversationId) {
        List<MessageDTO> messages = messageService.getConversationMessages(conversationId);
        return ResponseEntity.ok(messages);
    }

    /**
     * Send a new encrypted message.
     * POST /api/chat/send
     */
    @PostMapping("/send")
    public ResponseEntity<MessageDTO> sendMessage(@RequestBody SendMessageRequest request) {
        MessageDTO message = messageService.sendMessage(request);
        return ResponseEntity.ok(message);
    }
}
