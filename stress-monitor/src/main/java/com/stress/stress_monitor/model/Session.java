package com.stress.stress_monitor.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "sessions")
public class Session {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "user_id")
    private User user;

    private String mode;        // "COLECTARE" sau "ANALIZA"
    private int label;          // 0=relaxat, 1=stresat, -1=analiza libera
    private LocalDateTime startTime;
    private LocalDateTime endTime;

    // Getters
    public Long getId() { return id; }
    public User getUser() { return user; }
    public String getMode() { return mode; }
    public int getLabel() { return label; }
    public LocalDateTime getStartTime() { return startTime; }
    public LocalDateTime getEndTime() { return endTime; }

    // Setters
    public void setId(Long id) { this.id = id; }
    public void setUser(User user) { this.user = user; }
    public void setMode(String mode) { this.mode = mode; }
    public void setLabel(int label) { this.label = label; }
    public void setStartTime(LocalDateTime startTime) { this.startTime = startTime; }
    public void setEndTime(LocalDateTime endTime) { this.endTime = endTime; }
}