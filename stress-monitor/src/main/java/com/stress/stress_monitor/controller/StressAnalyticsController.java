package com.stress.stress_monitor.controller;

import com.stress.stress_monitor.dto.RelaxSessionDto;
import com.stress.stress_monitor.dto.StressStatsDto;
import com.stress.stress_monitor.dto.WeeklyTrendDto;
import com.stress.stress_monitor.model.RelaxSession;
import com.stress.stress_monitor.model.SensorReading;
import com.stress.stress_monitor.model.User;
import com.stress.stress_monitor.repository.RelaxSessionRepository;
import com.stress.stress_monitor.repository.SensorReadingRepository;
import com.stress.stress_monitor.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/stress")
@CrossOrigin(origins = "*")
public class StressAnalyticsController {

    private final UserService userService;
    private final SensorReadingRepository sensorReadingRepository;
    private final RelaxSessionRepository relaxSessionRepository;

    public StressAnalyticsController(UserService userService,
                                     SensorReadingRepository sensorReadingRepository,
                                     RelaxSessionRepository relaxSessionRepository) {
        this.userService = userService;
        this.sensorReadingRepository = sensorReadingRepository;
        this.relaxSessionRepository = relaxSessionRepository;
    }

    @GetMapping("/trends/weekly")
    public ResponseEntity<List<WeeklyTrendDto>> getWeeklyTrends(@RequestParam Long userId) {
        User user = userService.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        // Rolling last 7 days: (today - 6) → today
        LocalDate today = LocalDate.now();
        LocalDate startDate = today.minusDays(6);
        LocalDateTime start = startDate.atStartOfDay();
        LocalDateTime end = today.atTime(LocalTime.MAX);

        List<SensorReading> readings = sensorReadingRepository
                .findByUserAndTimestampBetween(user, start, end);

        Map<LocalDate, List<SensorReading>> byDay = readings.stream()
                .collect(Collectors.groupingBy(r -> r.getTimestamp().toLocalDate()));

        List<WeeklyTrendDto> trends = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            LocalDate date = startDate.plusDays(i);
            List<SensorReading> dayReadings = byDay.getOrDefault(date, Collections.emptyList());

            double avgStress = dayReadings.stream()
                    .mapToInt(r -> r.getStressScore() != null ? r.getStressScore() : 50)
                    .average()
                    .orElse(0); // 0 for days with no data

            boolean hasEvent = dayReadings.stream()
                    .anyMatch(r -> r.getStressScore() != null && r.getStressScore() > 70);

            String dayName = date.getDayOfWeek()
                    .getDisplayName(TextStyle.SHORT, Locale.ENGLISH);

            trends.add(new WeeklyTrendDto(dayName, (int) Math.round(avgStress), hasEvent));
        }
        return ResponseEntity.ok(trends);
    }

    @GetMapping("/stats")
    public ResponseEntity<StressStatsDto> getStats(@RequestParam Long userId) {
        User user = userService.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        // Rolling 7-day window
        LocalDate today = LocalDate.now();
        LocalDate startCurrent = today.minusDays(6);
        LocalDate endCurrent = today;
        LocalDate startPrev = startCurrent.minusDays(7);
        LocalDate endPrev = startCurrent.minusDays(1);

        StressStatsDto stats = computeStressStats(
                user, startCurrent, endCurrent, startPrev, endPrev);

        try {
            int relaxCurrent = (int) Math.round(
                    getTotalRelaxMinutes(user, startCurrent, endCurrent));
            int relaxPrev = (int) Math.round(
                    getTotalRelaxMinutes(user, startPrev, endPrev));
            stats.setRelaxTimeMinutes(relaxCurrent);
            stats.setRelaxTimeChangeMinutes(relaxCurrent - relaxPrev);
        } catch (Exception e) {
            stats.setRelaxTimeMinutes(0);
            stats.setRelaxTimeChangeMinutes(0);
        }

        return ResponseEntity.ok(stats);
    }

    private StressStatsDto computeStressStats(User user,
                                              LocalDate startCurr, LocalDate endCurr,
                                              LocalDate startPrev, LocalDate endPrev) {
        List<SensorReading> currReadings = sensorReadingRepository.findByUserAndTimestampBetween(
                user, startCurr.atStartOfDay(), endCurr.atTime(LocalTime.MAX));
        List<SensorReading> prevReadings = sensorReadingRepository.findByUserAndTimestampBetween(
                user, startPrev.atStartOfDay(), endPrev.atTime(LocalTime.MAX));

        int currSum = 0, currCount = 0;
        int peakStress = 0;
        LocalDateTime peakTimestamp = null;
        int stressEvents = 0;

        for (SensorReading r : currReadings) {
            int score = r.getStressScore() != null ? r.getStressScore() : 50;
            currSum += score;
            currCount++;
            if (score > peakStress) {
                peakStress = score;
                peakTimestamp = r.getTimestamp();
            }
            if (score > 70) stressEvents++;
        }
        int avgCurr = currCount == 0 ? 0 : currSum / currCount;

        int prevSum = 0, prevCount = 0, prevStressEvents = 0;
        for (SensorReading r : prevReadings) {
            int score = r.getStressScore() != null ? r.getStressScore() : 50;
            prevSum += score;
            prevCount++;
            if (score > 70) prevStressEvents++;
        }
        int avgPrev = prevCount == 0 ? 0 : prevSum / prevCount;

        int avgChangePercent = (avgPrev == 0) ? 0
                : (int) Math.round((avgCurr - avgPrev) * 100.0 / avgPrev);
        int eventsChange = stressEvents - prevStressEvents;

        String peakDay = (peakTimestamp != null)
                ? peakTimestamp.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.ENGLISH)
                : "N/A";
        String peakTimeStr = (peakTimestamp != null)
                ? peakTimestamp.format(DateTimeFormatter.ofPattern("h:mm a"))
                : "N/A";

        return new StressStatsDto(
                avgCurr, avgChangePercent, peakStress,
                peakDay, peakTimeStr, stressEvents, eventsChange);
    }

    private double getTotalRelaxMinutes(User user, LocalDate start, LocalDate end) {
        if (relaxSessionRepository == null) return 0;
        try {
            List<RelaxSession> sessions = relaxSessionRepository.findByUserAndStartedAtBetween(
                    user, start.atStartOfDay(), end.atTime(LocalTime.MAX));
            return sessions.stream().mapToInt(RelaxSession::getDurationMinutes).sum();
        } catch (Exception e) {
            return 0;
        }
    }

    @PostMapping("/relax/session")
    public ResponseEntity<?> saveRelaxSession(@RequestBody RelaxSessionDto dto,
                                              @RequestParam Long userId) {
        if (relaxSessionRepository == null) {
            return ResponseEntity.status(501).body("Relax sessions not supported");
        }
        User user = userService.findById(userId).orElseThrow();
        RelaxSession session = new RelaxSession();
        session.setUser(user);
        session.setType(dto.getType());
        session.setBreathingPattern(dto.getBreathingPattern());
        session.setDurationMinutes(dto.getDurationMinutes());
        session.setStartedAt(dto.getStartedAt());
        session.setEndedAt(dto.getEndedAt());
        session.setCompleted(true);
        relaxSessionRepository.save(session);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/last-activity")
    public ResponseEntity<?> getLastActivity(@RequestParam Long userId) {
        User user = userService.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        List<SensorReading> lastReadings = sensorReadingRepository
                .findTop5ByUserOrderByTimestampDesc(user);
        if (lastReadings.isEmpty()) {
            return ResponseEntity.ok(Map.of("exists", false));
        }

        SensorReading last = lastReadings.get(0);
        LocalDateTime lastTimestamp = last.getTimestamp();
        int lastStressScore = last.getStressScore();

        String currentStatus = "Gathering data...";
        if (lastReadings.size() >= 2) {
            int firstScore = lastReadings.get(lastReadings.size() - 1).getStressScore();
            int lastScore = lastReadings.get(0).getStressScore();
            if (lastScore < firstScore - 2)      currentStatus = "Stress levels decreasing";
            else if (lastScore > firstScore + 2) currentStatus = "Stress levels increasing";
            else                                 currentStatus = "Stress levels stable";
        }

        long diffSeconds = java.time.Duration.between(
                lastTimestamp, LocalDateTime.now()).getSeconds();
        String since;
        if (diffSeconds < 60)        since = diffSeconds + " seconds ago";
        else if (diffSeconds < 3600) since = (diffSeconds / 60) + " minutes ago";
        else                         since = (diffSeconds / 3600) + " hours ago";

        return ResponseEntity.ok(Map.of(
                "exists", true,
                "since", since,
                "currentStatus", currentStatus,
                "lastStressScore", lastStressScore
        ));
    }
}