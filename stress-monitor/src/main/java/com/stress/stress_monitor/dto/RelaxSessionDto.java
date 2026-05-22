package com.stress.stress_monitor.dto;

import java.time.LocalDateTime;

public class RelaxSessionDto {

    private String type;               // "breathing" sau "meditation"
    private String breathingPattern;   // opțional, pentru breathing
    private Integer durationMinutes;   // durata în minute
    private LocalDateTime startedAt;
    private LocalDateTime endedAt;

    // Constructor implicit
    public RelaxSessionDto() {}

    // Constructor cu toate câmpurile
    public RelaxSessionDto(String type, String breathingPattern, Integer durationMinutes,
                           LocalDateTime startedAt, LocalDateTime endedAt) {
        this.type = type;
        this.breathingPattern = breathingPattern;
        this.durationMinutes = durationMinutes;
        this.startedAt = startedAt;
        this.endedAt = endedAt;
    }

    // Getters și Setters
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getBreathingPattern() { return breathingPattern; }
    public void setBreathingPattern(String breathingPattern) { this.breathingPattern = breathingPattern; }

    public Integer getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(Integer durationMinutes) { this.durationMinutes = durationMinutes; }

    public LocalDateTime getStartedAt() { return startedAt; }
    public void setStartedAt(LocalDateTime startedAt) { this.startedAt = startedAt; }

    public LocalDateTime getEndedAt() { return endedAt; }
    public void setEndedAt(LocalDateTime endedAt) { this.endedAt = endedAt; }
}