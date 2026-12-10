package com.example.activitytrack;

public class ActivityRecord {
    public final long id;
    public final String type;
    public final long startTime;
    public final long durationSec;
    public final int steps;
    public final double distanceM;

    public ActivityRecord(long id, String type, long startTime,
                          long durationSec, int steps, double distanceM) {
        this.id = id;
        this.type = type;
        this.startTime = startTime;
        this.durationSec = durationSec;
        this.steps = steps;
        this.distanceM = distanceM;
    }
}