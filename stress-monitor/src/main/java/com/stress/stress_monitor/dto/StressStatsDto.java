package com.stress.stress_monitor.dto;

public class StressStatsDto {
    private int avgStress;
    private int avgChangePercent;
    private int peakStress;
    private String peakDay;
    private String peakTime;
    private int stressEvents;
    private int eventsChange;
    private int relaxTimeMinutes;
    private int relaxTimeChangeMinutes;

    // Constructor used by computeStressStats()
    public StressStatsDto(int avgStress, int avgChangePercent, int peakStress,
                          String peakDay, String peakTime, int stressEvents,
                          int eventsChange) {
        this.avgStress = avgStress;
        this.avgChangePercent = avgChangePercent;
        this.peakStress = peakStress;
        this.peakDay = peakDay;
        this.peakTime = peakTime;
        this.stressEvents = stressEvents;
        this.eventsChange = eventsChange;
        this.relaxTimeMinutes = 0;
        this.relaxTimeChangeMinutes = 0;
    }

    public StressStatsDto() {}

    public int getAvgStress() { return avgStress; }
    public void setAvgStress(int avgStress) { this.avgStress = avgStress; }

    public int getAvgChangePercent() { return avgChangePercent; }
    public void setAvgChangePercent(int avgChangePercent) { this.avgChangePercent = avgChangePercent; }

    public int getPeakStress() { return peakStress; }
    public void setPeakStress(int peakStress) { this.peakStress = peakStress; }

    public String getPeakDay() { return peakDay; }
    public void setPeakDay(String peakDay) { this.peakDay = peakDay; }

    public String getPeakTime() { return peakTime; }
    public void setPeakTime(String peakTime) { this.peakTime = peakTime; }

    public int getStressEvents() { return stressEvents; }
    public void setStressEvents(int stressEvents) { this.stressEvents = stressEvents; }

    public int getEventsChange() { return eventsChange; }
    public void setEventsChange(int eventsChange) { this.eventsChange = eventsChange; }

    public int getRelaxTimeMinutes() { return relaxTimeMinutes; }
    public void setRelaxTimeMinutes(int relaxTimeMinutes) { this.relaxTimeMinutes = relaxTimeMinutes; }

    public int getRelaxTimeChangeMinutes() { return relaxTimeChangeMinutes; }
    public void setRelaxTimeChangeMinutes(int relaxTimeChangeMinutes) { this.relaxTimeChangeMinutes = relaxTimeChangeMinutes; }
}