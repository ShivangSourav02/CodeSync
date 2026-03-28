package com.shivang.codesync.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * Message payload that travels through the system:
 * Client → WebSocket → EditorSocketHandler → Redis PUBLISH
 *                                                  ↓
 *                                    All ECS instances (SUBSCRIBE)
 *                                                  ↓
 *                                    Broadcast to local WS clients
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EditMessage implements Serializable {

    private String sessionId;
    private String username;
    private String content;
    private MessageType type;
    private int cursorPosition;

    public enum MessageType {
        EDIT,
        JOIN,
        LEAVE,
        CURSOR
    }
}
