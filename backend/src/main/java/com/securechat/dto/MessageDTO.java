package com.securechat.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.securechat.entity.Message;
import java.time.LocalDateTime;

/**
 * Data Transfer Object for chat message payloads.
 * Contains decrypted content for display in client UI, along with IV and status.
 */
public class MessageDTO {

    private Long id;
    private Long conversationId;
    private Long senderId;
    private String senderUsername;
    private String content; // Decrypted plaintext content for display
    private String iv;
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime timestamp;
    private Message.MessageStatus status;

    public MessageDTO() {
    }

    public MessageDTO(Long id, Long conversationId, Long senderId, String senderUsername, String content, String iv, LocalDateTime timestamp, Message.MessageStatus status) {
        this.id = id;
        this.conversationId = conversationId;
        this.senderId = senderId;
        this.senderUsername = senderUsername;
        this.content = content;
        this.iv = iv;
        this.timestamp = timestamp;
        this.status = status;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getConversationId() {
        return conversationId;
    }

    public void setConversationId(Long conversationId) {
        this.conversationId = conversationId;
    }

    public Long getSenderId() {
        return senderId;
    }

    public void setSenderId(Long senderId) {
        this.senderId = senderId;
    }

    public String getSenderUsername() {
        return senderUsername;
    }

    public void setSenderUsername(String senderUsername) {
        this.senderUsername = senderUsername;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getIv() {
        return iv;
    }

    public void setIv(String iv) {
        this.iv = iv;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }

    public Message.MessageStatus getStatus() {
        return status;
    }

    public void setStatus(Message.MessageStatus status) {
        this.status = status;
    }
}
