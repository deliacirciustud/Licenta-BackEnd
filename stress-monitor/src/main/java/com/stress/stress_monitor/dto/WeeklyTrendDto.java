package com.stress.stress_monitor.dto;

public class WeeklyTrendDto {
    private String day;
    private int stressLevel;
    private boolean hasEvent;

    public WeeklyTrendDto() {}

    public WeeklyTrendDto(String day, int stressLevel, boolean hasEvent) {
        this.day = day;
        this.stressLevel = stressLevel;
        this.hasEvent = hasEvent;
    }

    // Getters și setters
    public String getDay() { return day; }
    public void setDay(String day) { this.day = day; }
    public int getStressLevel() { return stressLevel; }
    public void setStressLevel(int stressLevel) { this.stressLevel = stressLevel; }
    public boolean isHasEvent() { return hasEvent; }
    public void setHasEvent(boolean hasEvent) { this.hasEvent = hasEvent; }
}