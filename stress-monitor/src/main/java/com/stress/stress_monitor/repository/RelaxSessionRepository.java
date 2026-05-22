package com.stress.stress_monitor.repository;

import com.stress.stress_monitor.model.RelaxSession;
import com.stress.stress_monitor.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface RelaxSessionRepository extends JpaRepository<RelaxSession, Long> {

    List<RelaxSession> findByUserAndStartedAtBetween(User user, LocalDateTime start, LocalDateTime end);
}