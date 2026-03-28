package com.shivang.codesync.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.shivang.codesync.handler.EditorSocketHandler;
import com.shivang.codesync.model.EditMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class RedisMessageSubscriber {

    private static final Logger logger = LoggerFactory.getLogger(RedisMessageSubscriber.class);

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private EditorSocketHandler editorSocketHandler;

    public void onMessage(String message) {
        try {
            EditMessage editMessage = objectMapper.readValue(message, EditMessage.class);
            logger.debug("Received from Redis: session={}, user={}",
                    editMessage.getSessionId(), editMessage.getUsername());
            editorSocketHandler.broadcastToSession(editMessage);
        } catch (JsonProcessingException e) {
            logger.error("Failed to deserialize Redis message: {}", message, e);
        }
    }
}
