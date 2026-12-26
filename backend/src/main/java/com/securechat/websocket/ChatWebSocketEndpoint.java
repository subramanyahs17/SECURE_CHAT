package com.securechat.websocket;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.securechat.entity.User;
import com.securechat.service.MessageService;
import com.securechat.service.UserService;
import jakarta.websocket.*;
import jakarta.websocket.server.ServerEndpoint;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Enterprise Jakarta WebSocket Endpoint registered at '/ws'.
 * Manages real-time message routing, typing events, and online/offline status updates.
 */
@Component
@ServerEndpoint("/ws")
public class ChatWebSocketEndpoint {

    private static UserService userService;
    private static MessageService messageService;
    private static ObjectMapper objectMapper = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    // Concurrent Thread-Safe Session Map: userId -> Session
    private static final Map<Long, Session> userSessions = new ConcurrentHashMap<>();
    // Reverse Map: sessionId -> userId
    private static final Map<String, Long> sessionToUser = new ConcurrentHashMap<>();

    @Autowired
    public void setUserService(UserService userService) {
        ChatWebSocketEndpoint.userService = userService;
    }

    @Autowired
    public void setMessageService(MessageService messageService) {
        ChatWebSocketEndpoint.messageService = messageService;
    }

    /**
     * DTO for incoming/outgoing WebSocket Frame JSON payloads.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class WebSocketFrame {
        private String type; // JOIN, CHAT_MESSAGE, TYPING, USER_STATUS
        private Long senderId;
        private String senderUsername;
        private Long recipientId;
        private String recipientUsername;
        private String content;
        private Boolean isTyping;
        private User.UserStatus userStatus;
        private Long conversationId;
        private Long messageId;
        private String timestamp;

        public WebSocketFrame() {}

        public String getType() { return type; }
        public void setType(String type) { this.type = type; }

        public Long getSenderId() { return senderId; }
        public void setSenderId(Long senderId) { this.senderId = senderId; }

        public String getSenderUsername() { return senderUsername; }
        public void setSenderUsername(String senderUsername) { this.senderUsername = senderUsername; }

        public Long getRecipientId() { return recipientId; }
        public void setRecipientId(Long recipientId) { this.recipientId = recipientId; }

        public String getRecipientUsername() { return recipientUsername; }
        public void setRecipientUsername(String recipientUsername) { this.recipientUsername = recipientUsername; }

        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }

        public Boolean getIsTyping() { return isTyping; }
        public void setIsTyping(Boolean isTyping) { this.isTyping = isTyping; }

        public User.UserStatus getUserStatus() { return userStatus; }
        public void setUserStatus(User.UserStatus userStatus) { this.userStatus = userStatus; }

        public Long getConversationId() { return conversationId; }
        public void setConversationId(Long conversationId) { this.conversationId = conversationId; }

        public Long getMessageId() { return messageId; }
        public void setMessageId(Long messageId) { this.messageId = messageId; }

        public String getTimestamp() { return timestamp; }
        public void setTimestamp(String timestamp) { this.timestamp = timestamp; }
    }

    @OnOpen
    public void onOpen(Session session) {
        // Socket opened
    }

    @OnMessage
    public void onMessage(String message, Session session) throws IOException {
        if (message == null || message.trim().isEmpty()) return;

        WebSocketFrame frame = objectMapper.readValue(message, WebSocketFrame.class);
        if (frame.getType() == null) return;

        switch (frame.getType()) {
            case "JOIN":
                handleJoinEvent(session, frame);
                break;

            case "CHAT_MESSAGE":
                handleChatMessageEvent(frame);
                break;

            case "TYPING":
                handleTypingEvent(frame);
                break;

            default:
                break;
        }
    }

    private void handleJoinEvent(Session session, WebSocketFrame frame) throws IOException {
        if (frame.getSenderId() != null) {
            userSessions.put(frame.getSenderId(), session);
            sessionToUser.put(session.getId(), frame.getSenderId());

            if (userService != null) {
                userService.updateUserStatus(frame.getSenderUsername(), User.UserStatus.ONLINE);
            }

            // Broadcast ONLINE status event to all active sessions
            WebSocketFrame statusFrame = new WebSocketFrame();
            statusFrame.setType("USER_STATUS");
            statusFrame.setSenderId(frame.getSenderId());
            statusFrame.setSenderUsername(frame.getSenderUsername());
            statusFrame.setUserStatus(User.UserStatus.ONLINE);

            broadcastToAll(statusFrame);
        }
    }

    private void handleChatMessageEvent(WebSocketFrame frame) throws IOException {
        if (frame.getRecipientId() == null || frame.getContent() == null) {
            return;
        }

        // Message is already persisted by REST /api/chat/send.
        // Relay the frame to the recipient so it appears live, like WhatsApp.
        Session recipientSession = userSessions.get(frame.getRecipientId());
        if (recipientSession != null && recipientSession.isOpen()) {
            sendFrame(recipientSession, frame);
        }
    }

    private void handleTypingEvent(WebSocketFrame frame) throws IOException {
        if (frame.getRecipientId() != null) {
            Session recipientSession = userSessions.get(frame.getRecipientId());
            if (recipientSession != null && recipientSession.isOpen()) {
                sendFrame(recipientSession, frame);
            }
        }
    }

    @OnClose
    public void onClose(Session session) {
        Long userId = sessionToUser.remove(session.getId());
        if (userId != null) {
            userSessions.remove(userId);

            if (userService != null) {
                userService.getUserById(userId).ifPresent(user -> {
                    userService.updateUserStatus(user.getUsername(), User.UserStatus.OFFLINE);

                    // Broadcast OFFLINE status to all remaining active clients
                    WebSocketFrame statusFrame = new WebSocketFrame();
                    statusFrame.setType("USER_STATUS");
                    statusFrame.setSenderId(user.getId());
                    statusFrame.setSenderUsername(user.getUsername());
                    statusFrame.setUserStatus(User.UserStatus.OFFLINE);

                    try {
                        broadcastToAll(statusFrame);
                    } catch (IOException ignored) {}
                });
            }
        }
    }

    @OnError
    public void onError(Session session, Throwable throwable) {
        // Handle socket errors cleanly
    }

    private void sendFrame(Session session, WebSocketFrame frame) throws IOException {
        String json = objectMapper.writeValueAsString(frame);
        session.getBasicRemote().sendText(json);
    }

    private void broadcastToAll(WebSocketFrame frame) throws IOException {
        String json = objectMapper.writeValueAsString(frame);
        for (Session s : userSessions.values()) {
            if (s.isOpen()) {
                s.getBasicRemote().sendText(json);
            }
        }
    }
}
