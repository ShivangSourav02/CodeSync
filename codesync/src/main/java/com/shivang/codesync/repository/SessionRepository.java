package com.shivang.codesync.repository;

import com.shivang.codesync.model.CollaborationSession;
import com.shivang.codesync.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SessionRepository extends JpaRepository<CollaborationSession, Long> {
    Optional<CollaborationSession> findBySessionId(String sessionId);
    List<CollaborationSession> findByOwner(User owner);
    boolean existsBySessionId(String sessionId);
}
