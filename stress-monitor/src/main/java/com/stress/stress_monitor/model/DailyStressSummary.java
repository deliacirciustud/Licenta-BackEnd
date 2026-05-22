package com.stress.stress_monitor.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalTime;

@Entity
@Table(name = "daily_stress_summary", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"user_id", "date"})
})
public class DailyStressSummary {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false)
    private LocalDate date;

    private Integer avgStressLevel;

    private Integer peakStressLevel;

    private LocalTime peakTime;

    private Integer stressEventCount;

    private Integer totalRecoveryMinutes; // în minute

    // Constructori
    public DailyStressSummary() {}

    // Getters și setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }

    public Integer getAvgStressLevel() { return avgStressLevel; }
    public void setAvgStressLevel(Integer avgStressLevel) { this.avgStressLevel = avgStressLevel; }

    public Integer getPeakStressLevel() { return peakStressLevel; }
    public void setPeakStressLevel(Integer peakStressLevel) { this.peakStressLevel = peakStressLevel; }

    public LocalTime getPeakTime() { return peakTime; }
    public void setPeakTime(LocalTime peakTime) { this.peakTime = peakTime; }

    public Integer getStressEventCount() { return stressEventCount; }
    public void setStressEventCount(Integer stressEventCount) { this.stressEventCount = stressEventCount; }

    public Integer getTotalRecoveryMinutes() { return totalRecoveryMinutes; }
    public void setTotalRecoveryMinutes(Integer totalRecoveryMinutes) { this.totalRecoveryMinutes = totalRecoveryMinutes; }
}