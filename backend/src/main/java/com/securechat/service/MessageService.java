package com.securechat.service;

import com.securechat.dto.MessageDTO;
import com.securechat.dto.SendMessageRequest;
import com.securechat.entity.Conversation;
import com.securechat.entity.Message;
import com.securechat.entity.User;
import com.securechat.encryption.AESGCMService;
import com.securechat.repository.ConversationRepository;
import com.securechat.repository.MessageRepository;
import com.securechat.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

/**
 * Core Messaging Service managing 1-to-1 conversations, AES-GCM message encryption,
 * database persistence, and multithreaded concurrent message processing via ExecutorService.
 */
@Service
public class MessageService {

    private final MessageRepository messageRepository;
    private final ConversationRepository conversationRepository;
    private final UserRepository userRepository;
    private final AESGCMService aesgcmService;

    // Multithreading: Thread pool dedicated to background message processing tasks
    private final ExecutorService executorService = Executors.newFixedThreadPool(10);

    public MessageService(MessageRepository messageRepository,
                          ConversationRepository conversationRepository,
                          UserRepository userRepository,
                          AESGCMService aesgcmService) {
        this.messageRepository = messageRepository;
        this.conversationRepository = conversationRepository;
        this.userRepository = userRepository;
        this.aesgcmService = aesgcmService;
    }

    /**
     * Retrieves or creates a 1-to-1 conversation between two users.
     */
    @Transactional
    public Conversation getOrCreateConversation(Long userOneId, Long userTwoId) {
        User userOne = userRepository.findById(userOneId)
                .orElseThrow(() -> new IllegalArgumentException("User 1 not found: " + userOneId));
        User userTwo = userRepository.findById(userTwoId)
                .orElseThrow(() -> new IllegalArgumentException("User 2 not found: " + userTwoId));

        return conversationRepository.findBetweenUsers(userOne, userTwo)
                .orElseGet(() -> conversationRepository.save(new Conversation(userOne, userTwo)));
    }

    /**
     * Synchronous message processing: Encrypts plaintext message with AES-GCM and persists to MySQL.
     */
    @Transactional
    public MessageDTO sendMessage(SendMessageRequest request) {
        if (request.getContent() == null || request.getContent().trim().isEmpty()) {
            throw new IllegalArgumentException("Message content cannot be empty");
        }

        Conversation conversation = getOrCreateConversation(request.getSenderId(), request.getRecipientId());
        User sender = userRepository.findById(request.getSenderId())
                .orElseThrow(() -> new IllegalArgumentException("Sender not found: " + request.getSenderId()));

        // 1. AES-GCM Encryption with unique random IV
        AESGCMService.EncryptedResult encryptedResult = aesgcmService.encrypt(request.getContent().trim());

        // 2. Create Message Entity with ciphertext & IV
        Message message = new Message(
                conversation,
                sender,
                encryptedResult.getCiphertext(),
                encryptedResult.getIv()
        );

        // 3. Save to MySQL via JPA
        Message savedMessage = messageRepository.save(message);

        // 4. Return DTO with decrypted content for caller
        return new MessageDTO(
                savedMessage.getId(),
                conversation.getId(),
                sender.getId(),
                sender.getUsername(),
                request.getContent().trim(),
                savedMessage.getIv(),
                savedMessage.getTimestamp(),
                savedMessage.getStatus()
        );
    }

    /**
     * Multithreaded Async Message Processing.
     * Uses ExecutorService thread pool to process message encryption and persistence
     * asynchronously without blocking the calling thread.
     */
    public CompletableFuture<MessageDTO> sendMessageAsync(SendMessageRequest request) {
        return CompletableFuture.supplyAsync(() -> sendMessage(request), executorService);
    }

    /**
     * Retrieves all messages for a conversation, decrypting each ciphertext payload via AES-GCM.
     */
    @Transactional(readOnly = true)
    public List<MessageDTO> getConversationMessages(Long conversationId) {
        List<Message> messages = messageRepository.findByConversationIdOrderByTimestampAsc(conversationId);

        return messages.stream().map(msg -> {
            String decryptedText;
            try {
                decryptedText = aesgcmService.decrypt(msg.getEncryptedContent(), msg.getIv());
            } catch (Exception e) {
                decryptedText = "[Decryption Failed: Message Tampered]";
            }
            return new MessageDTO(
                    msg.getId(),
                    msg.getConversation().getId(),
                    msg.getSender().getId(),
                    msg.getSender().getUsername(),
                    decryptedText,
                    msg.getIv(),
                    msg.getTimestamp(),
                    msg.getStatus()
            );
        }).collect(Collectors.toList());
    }

    /**
     * Clean shutdown of thread pool on application exit.
     */
    public void shutdownThreadPool() {
        executorService.shutdown();
    }
}
