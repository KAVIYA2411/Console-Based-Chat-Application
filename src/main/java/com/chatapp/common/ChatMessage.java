package com.chatapp.common;

import java.io.Serializable;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public class ChatMessage implements Serializable {

    private static final long serialVersionUID = 1L;

    public enum Type {
        USER_MESSAGE,   // Normal chat message from a user
        JOIN,           // User joined the chat
        LEAVE,          // User left the chat
        SERVER_INFO,    // Server broadcast / system info
        PRIVATE         // Private message (whisper)
    }

    private final String sender;
    private final String content;
    private final Type type;
    private final String timestamp;
    private final String recipient; // null for broadcast, username for private

    // Constructors 

    public ChatMessage(String sender, String content, Type type) {
        this(sender, content, type, null);
    }

    public ChatMessage(String sender, String content, Type type, String recipient) {
        this.sender    = sender;
        this.content   = content;
        this.type      = type;
        this.recipient = recipient;
        this.timestamp = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
    }

    // Getters 

    public String getSender()    { return sender; }
    public String getContent()   { return content; }
    public Type   getType()      { return type; }
    public String getTimestamp() { return timestamp; }
    public String getRecipient() { return recipient; }


    @Override
    public String toString() {
        return switch (type) {
            case JOIN        -> String.format("[%s] *** %s joined the chat ***", timestamp, sender);
            case LEAVE       -> String.format("[%s] *** %s left the chat ***",  timestamp, sender);
            case SERVER_INFO -> String.format("[%s] [SERVER] %s",               timestamp, content);
            case PRIVATE     -> String.format("[%s] [PM from %s] %s",           timestamp, sender, content);
            case USER_MESSAGE-> String.format("[%s] %s: %s",                    timestamp, sender, content);
        };
    }
}
