package com.example.activitytrack;

import java.util.Locale;

public class Format {
    public static String duration(long seconds) {
        long h = seconds / 3600;
        long m = (seconds % 3600) / 60;
        long s = seconds % 60;
        if (h > 0) {
            return String.format(Locale.getDefault(), "%d:%02d:%02d", h, m, s);
        }
        return String.format(Locale.getDefault(), "%02d:%02d", m, s);
    }

    public static String distance(double meters) {
        return String.format(Locale.getDefault(), "%.2f km", meters / 1000.0);
    }

    public static String speed(double meters, long seconds) {
        double kmh = seconds > 0 ? (meters / seconds) * 3.6 : 0;
        return String.format(Locale.getDefault(), "%.1f km/h", kmh);
    }

    public static String icon(String type) {
        if ("Running".equals(type)) {
            return "🏃";
        }
        if ("Cycling".equals(type)) {
            return "🚴";
        }
        return "🚶";
    }
}