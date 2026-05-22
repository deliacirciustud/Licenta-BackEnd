package com.stress.stress_monitor.service;

import com.stress.stress_monitor.model.Session;
import com.stress.stress_monitor.model.User;
import com.stress.stress_monitor.repository.SessionRepository;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class SessionService {

    private final SessionRepository sessionRepository;

    public SessionService(SessionRepository sessionRepository) {
        this.sessionRepository = sessionRepository;
    }

    public Session startSession(User user, String mode, int label) {
        Session session = new Session();
        session.setUser(user);
        session.setMode(mode);
        session.setLabel(label);
        session.setStartTime(LocalDateTime.now());
        return sessionRepository.save(session);
    }

    public Session stopSession(Long sessionId) {
        Session session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new RuntimeException("Sesiune negasita"));
        session.setEndTime(LocalDateTime.now());
        return sessionRepository.save(session);
    }

    public List<Session> getSessionsByUser(Long userId) {
        return sessionRepository.findByUserId(userId);
    }
    public Optional<Session> getSessionById(Long sessionId) {
        return sessionRepository.findById(sessionId);
    }
}