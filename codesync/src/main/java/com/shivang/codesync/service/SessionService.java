package com.shivang.codesync.service;

import com.shivang.codesync.dto.SessionDto;
import com.shivang.codesync.model.CollaborationSession;
import com.shivang.codesync.model.User;
import com.shivang.codesync.repository.SessionRepository;
import com.shivang.codesync.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class SessionService {

    @Autowired
    private SessionRepository sessionRepository;

    @Autowired
    private UserRepository userRepository;

    @Transactional
    public SessionDto.SessionResponse createSession(SessionDto.CreateSessionRequest request) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User owner = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found: " + username));

        String sessionId = UUID.randomUUID().toString();

        CollaborationSession session = CollaborationSession.builder()
                .sessionId(sessionId)
                .language(request.getLanguage())
                .content(request.getInitialContent())
                .owner(owner)
                .build();

        sessionRepository.save(session);
        return toResponse(session);
    }

    public SessionDto.SessionResponse getSession(String sessionId) {
        CollaborationSession session = sessionRepository.findBySessionId(sessionId)
                .orElseThrow(() -> new RuntimeException("Session not found: " + sessionId));
        return toResponse(session);
    }

    public List<SessionDto.SessionResponse> getMySessions() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User owner = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));

        return sessionRepository.findByOwner(owner)
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public SessionDto.SessionResponse updateContent(String sessionId, String content) {
        CollaborationSession session = sessionRepository.findBySessionId(sessionId)
                .orElseThrow(() -> new RuntimeException("Session not found: " + sessionId));
        session.setContent(content);
        sessionRepository.save(session);
        return toResponse(session);
    }

    private SessionDto.SessionResponse toResponse(CollaborationSession session) {
        return new SessionDto.SessionResponse(
                session.getSessionId(),
                session.getLanguage(),
                session.getContent(),
                session.getOwner().getUsername(),
                session.getCreatedAt().toString()
        );
    }
}
