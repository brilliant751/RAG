package com.example.plugin.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 聊天消息模型
 */
public class ChatMessage {

    public enum Role {
        USER, ASSISTANT, SYSTEM
    }

    private Role role;
    private String content;
    private LocalDateTime timestamp;
    private List<DocumentChunk> sources;

    public ChatMessage(Role role, String content) {
        this.role = role;
        this.content = content;
        this.timestamp = LocalDateTime.now();
        this.sources = new ArrayList<>();
    }

    public ChatMessage(Role role, String content, List<DocumentChunk> sources) {
        this.role = role;
        this.content = content;
        this.timestamp = LocalDateTime.now();
        this.sources = sources != null ? sources : new ArrayList<>();
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }

    public List<DocumentChunk> getSources() {
        return sources;
    }

    public void setSources(List<DocumentChunk> sources) {
        this.sources = sources;
    }

    public boolean hasSources() {
        return sources != null && !sources.isEmpty();
    }
}


