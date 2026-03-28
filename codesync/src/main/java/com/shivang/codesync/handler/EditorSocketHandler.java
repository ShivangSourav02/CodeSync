package com.shivang.codesync.handler;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.shivang.codesync.model.EditMessage;
import com.shivang.codesync.service.RedisMessagePublisher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;

/**
 * Handles WebSocket lifecycle and message routing.
 *
 * Sessions are grouped by sessionId so edits only broadcast
 * to users in the same collaboration room.
 *
 * For multi-instance deployments on ECS, edits are published
 * to Redis so all instances can forward to their local clients.
 */
@Component
public class EditorSocketHandler extends TextWebSocketHandler {

    private static final Logger logger = LoggerFactory.getLogger(EditorSocketHandler.class);

    // Map of sessionId → set of WebSocket connections in that room
    // ConcurrentHashMap and CopyOnWriteArraySet are thread-safe collections
    private final Map<String, Set<WebSocketSession>> sessionRooms = new ConcurrentHashMap<>();

    @Autowired
    private RedisMessagePublisher redisMessagePublisher;

    @Autowired
    private ObjectMapper objectMapper;

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        String sessionId = extractSessionId(session);
        sessionRooms.computeIfAbsent(sessionId, k -> new CopyOnWriteArraySet<>()).add(session);
        logger.info("Client connected: wsSession={}, room={}, totalInRoom={}",
                session.getId(), sessionId, sessionRooms.get(sessionId).size());
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws IOException {
        String payload = message.getPayload();
        logger.debug("Received message from wsSession={}: {}", session.getId(), payload);

        EditMessage editMessage = objectMapper.readValue(payload, EditMessage.class);

        // Publish to Redis — this fans out to ALL ECS instances
        redisMessagePublisher.publish(editMessage);
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        String sessionId = extractSessionId(session);
        Set<WebSocketSession> room = sessionRooms.get(sessionId);
        if (room != null) {
            room.remove(session);
            if (room.isEmpty()) {
                sessionRooms.remove(sessionId);
            }
        }
        logger.info("Client disconnected: wsSession={}, room={}", session.getId(), sessionId);
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) {
        logger.error("WebSocket transport error for session {}: {}", session.getId(), exception.getMessage());
    }

    /**
     * Called by RedisMessageSubscriber when a message arrives from Redis.
     * Broadcasts the edit to all WebSocket clients in the same room,
     * except the sender (to avoid echo).
     */
    public void broadcastToSession(EditMessage message) {
        Set<WebSocketSession> room = sessionRooms.get(message.getSessionId());
        if (room == null || room.isEmpty()) return;

        try {
            String json = objectMapper.writeValueAsString(message);
            TextMessage textMessage = new TextMessage(json);

            for (WebSocketSession wsSession : room) {
                if (wsSession.isOpen()) {
                    // Skip the sender to avoid echo
                    String senderWsId = (String) wsSession.getAttributes().get("senderWsId");
                    if (!message.getUsername().equals(senderWsId)) {
                        synchronized (wsSession) {
                            wsSession.sendMessage(textMessage);
                        }
                    }
                }
            }
        } catch (IOException e) {
            logger.error("Failed to broadcast message to session {}", message.getSessionId(), e);
        }
    }

    private String extractSessionId(WebSocketSession session) {
        // URI: /ws/collaboration/{sessionId}
        String path = session.getUri().getPath();
        return path.substring(path.lastIndexOf('/') + 1);
    }
}
