package com.stress.stress_monitor.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "sensor_readings")
public class SensorReading {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private LocalDateTime timestamp;
    private int bpm;
    private int ibi;
    private int gsr;
    private float temp;
    private boolean finger;
    private int label;
    private Integer stressScore;

    @ManyToOne
    @JoinColumn(name = "user_id")
    private User user;

    @ManyToOne
    @JoinColumn(name = "session_id")
    private Session session;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }
    public int getBpm() { return bpm; }
    public void setBpm(int bpm) { this.bpm = bpm; }
    public int getIbi() { return ibi; }
    public void setIbi(int ibi) { this.ibi = ibi; }
    public int getGsr() { return gsr; }
    public void setGsr(int gsr) { this.gsr = gsr; }
    public float getTemp() { return temp; }
    public void setTemp(float temp) { this.temp = temp; }
    public boolean isFinger() { return finger; }
    public void setFinger(boolean finger) { this.finger = finger; }
    public int getLabel() { return label; }
    public void setLabel(int label) { this.label = label; }
    public Integer getStressScore() { return stressScore; }
    public void setStressScore(Integer stressScore) { this.stressScore = stressScore; } // ← fix: era this.stressScore=stressScore cu param greșit
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public Session getSession() { return session; }
    public void setSession(Session session) { this.session = session; }
}