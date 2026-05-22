package com.stress.stress_monitor.repository;

import com.stress.stress_monitor.model.SensorReading;
import com.stress.stress_monitor.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface SensorReadingRepository extends JpaRepository<SensorReading, Long> {
    List<SensorReading> findByUserAndTimestampBetween(User user, LocalDateTime start, LocalDateTime end);
    @Query("SELECT FUNCTION('DATE', r.timestamp) as date, AVG((r.bpm - 60) * 100 / 60 + (r.gsr - 2) * 100 / 18) as avgStress " +
            "FROM SensorReading r WHERE r.user.id = :userId AND r.timestamp BETWEEN :start AND :end " +
            "GROUP BY FUNCTION('DATE', r.timestamp) ORDER BY date")
    List<Object[]> findWeeklyAvgStress(@Param("userId") Long userId, @Param("start") LocalDateTime start, @Param("end") LocalDateTime end);
    List<SensorReading> findTop5ByUserOrderByTimestampDesc(User user);
    // Adaugă în interfața existentă SensorReadingRepository:
    List<SensorReading> findTop10ByUserOrderByTimestampDesc(User user);
}