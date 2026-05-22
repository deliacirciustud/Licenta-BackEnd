package com.stress.stress_monitor.repository;

import com.stress.stress_monitor.model.DailyStressSummary;
import com.stress.stress_monitor.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface DailyStressSummaryRepository extends JpaRepository<DailyStressSummary, Long> {
    Optional<DailyStressSummary> findByUserAndDate(User user, LocalDate date);
    List<DailyStressSummary> findByUserAndDateBetweenOrderByDateAsc(User user, LocalDate start, LocalDate end);
}