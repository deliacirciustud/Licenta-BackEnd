package com.stress.stress_monitor.model;

public class SensorReadingRequest {
    private int bpm;
    private int ibi;
    private int gsr;
    private float temp;
    private boolean finger;
    private int label;
    private Long userId;
    private Long sessionId;
    private Integer stressScore;

    public Integer getStressScore() { return stressScore; }
    public void setStressScore(Integer stressScore) { this.stressScore = stressScore; }

    // Getters și Setters (adaugă‑i pe toți)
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

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public Long getSessionId() { return sessionId; }
    public void setSessionId(Long sessionId) { this.sessionId = sessionId; }
}