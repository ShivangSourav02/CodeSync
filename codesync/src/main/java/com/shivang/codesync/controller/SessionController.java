package com.shivang.codesync.controller;

import com.shivang.codesync.dto.SessionDto;
import com.shivang.codesync.service.SessionService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/sessions")
public class SessionController {

    @Autowired
    private SessionService sessionService;

    /**
     * POST /api/sessions
     * Creates a new collaboration session. Requires JWT in Authorization header.
     * Body: { "language": "java", "initialContent": "public class Main {}" }
     */
    @PostMapping
    public ResponseEntity<SessionDto.SessionResponse> createSession(
            @Valid @RequestBody SessionDto.CreateSessionRequest request) {
        return ResponseEntity.ok(sessionService.createSession(request));
    }

    /**
     * GET /api/sessions/{sessionId}
     * Fetch session details (content, language, owner).
     * Used by clients to load existing session state before connecting via WebSocket.
     */
    @GetMapping("/{sessionId}")
    public ResponseEntity<SessionDto.SessionResponse> getSession(@PathVariable String sessionId) {
        return ResponseEntity.ok(sessionService.getSession(sessionId));
    }

    /**
     * GET /api/sessions/my
     * Returns all sessions owned by the currently authenticated user.
     */
    @GetMapping("/my")
    public ResponseEntity<List<SessionDto.SessionResponse>> getMySessions() {
        return ResponseEntity.ok(sessionService.getMySessions());
    }

    /**
     * PUT /api/sessions/{sessionId}/content
     * Persists the latest editor content to the database.
     * Called periodically to ensure code is not lost if clients disconnect.
     */
    @PutMapping("/{sessionId}/content")
    public ResponseEntity<SessionDto.SessionResponse> updateContent(
            @PathVariable String sessionId,
            @RequestBody String content) {
        return ResponseEntity.ok(sessionService.updateContent(sessionId, content));
    }
}
