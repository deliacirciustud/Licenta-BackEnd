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
    @ManyToOne
    @JoinColumn(name = "user_id")
    private User user;

    @ManyToOne
    @JoinColumn(name = "session_id")
    private Session session;

    // Getters
    public User getUser() { return user; }
    public Session getSession() { return session; }

    // Setters
    public void setUser(User user) { this.user = user; }
    public void setSession(Session session) { this.session = session; }
    // Getters
    public Long getId() { return id; }
    public LocalDateTime getTimestamp() { return timestamp; }
    public int getBpm() { return bpm; }
    public int getIbi() { return ibi; }
    public int getGsr() { return gsr; }
    public float getTemp() { return temp; }
    public boolean isFinger() { return finger; }
    public int getLabel() { return label; }

    // Setters
    public void setId(Long id) { this.id = id; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }
    public void setBpm(int bpm) { this.bpm = bpm; }
    public void setIbi(int ibi) { this.ibi = ibi; }
    public void setGsr(int gsr) { this.gsr = gsr; }
    public void setTemp(float temp) { this.temp = temp; }
    public void setFinger(boolean finger) { this.finger = finger; }
    public void setLabel(int label) { this.label = label; }
}