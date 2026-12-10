package com.example.activitytrack;

import android.content.Context;
import android.content.SharedPreferences;

public class UserSettings {
    private static final String PREFS = "activitytrack_settings";
    private static final String KEY_NAME = "name";
    private static final String KEY_HEIGHT = "height_cm";
    private static final String KEY_GOAL = "daily_goal";

    public static final int DEFAULT_HEIGHT = 170;
    public static final int DEFAULT_GOAL = 8000;

    private final SharedPreferences prefs;

    public UserSettings(Context context) {
        prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public String getName() {
        return prefs.getString(KEY_NAME, "");
    }

    public int getHeightCm() {
        return prefs.getInt(KEY_HEIGHT, DEFAULT_HEIGHT);
    }

    public int getDailyGoal() {
        return prefs.getInt(KEY_GOAL, DEFAULT_GOAL);
    }

    public void save(String name, int heightCm, int dailyGoal) {
        prefs.edit().putString(KEY_NAME, name).putInt(KEY_HEIGHT, heightCm).putInt(KEY_GOAL, dailyGoal).apply();
    }

    // lenght of a step estimated with the height
    public double stepLength(boolean running) {
        double heightMeters = getHeightCm() / 100.0;
        if (running){
            return heightMeters * 0.65;


        }else {
            return heightMeters * 0.415;
        }
    }
}