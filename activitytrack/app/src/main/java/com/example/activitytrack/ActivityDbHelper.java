package com.example.activitytrack;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import java.util.Calendar;

public class ActivityDbHelper extends SQLiteOpenHelper {
    private static final String DB_NAME = "activitytrack.db";
    private static final int DB_VERSION = 1;

    public static final String TABLE = "TABLE_ACTIVITIES";
    public static final String COL_ID = "ID";
    public static final String COL_TYPE = "TYPE";
    public static final String COL_START = "START_TIME";
    public static final String COL_DURATION = "DURATION";
    public static final String COL_STEPS = "STEPS";
    public static final String COL_DISTANCE = "DISTANCE";

    public ActivityDbHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }


    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE + " (" + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " + COL_TYPE + " TEXT, " + COL_START + " INTEGER, "
                + COL_DURATION + " INTEGER, " + COL_STEPS + " INTEGER, " + COL_DISTANCE + " REAL)");
    }



    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE);
        onCreate(db);
    }

    public void insert(ActivityRecord r) {
        ContentValues v = new ContentValues();
        v.put(COL_TYPE, r.type);
        v.put(COL_START, r.startTime);
        v.put(COL_DURATION, r.durationSec);
        v.put(COL_STEPS, r.steps);
        v.put(COL_DISTANCE, r.distanceM);
        getWritableDatabase().insert(TABLE, null, v);
    }


    // Return {number, distance (m), step, time (s)} for the activitys from sinceMs
    public double[] getTotals(long sinceMs) {
        return getTotals(sinceMs, null);
    }

    public double[] getTotals(long sinceMs, String type) {
        String sql = "SELECT COUNT(*), IFNULL(SUM(" + COL_DISTANCE + "),0), IFNULL(SUM(" + COL_STEPS + "),0), IFNULL(SUM(" + COL_DURATION + "),0) FROM " + TABLE
                + " WHERE " + COL_START + " >= ?" + (type != null ? " AND " + COL_TYPE + " = ?" : "");
        String[] args = type != null ? new String[]{String.valueOf(sinceMs), type} : new String[]{String.valueOf(sinceMs)};
        try (Cursor c = getReadableDatabase().rawQuery(sql, args)) {
            c.moveToFirst();
            return new double[]{c.getDouble(0), c.getDouble(1), c.getDouble(2), c.getDouble(3)};
        }
    }

    // Distance per day for last N days
    public double[] getDailyDistances(int days) {
        double[] result = new double[days];

        long[] bounds = new long[days + 1];
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        cal.add(Calendar.DAY_OF_YEAR, -(days - 1));
        for (int i = 0; i <= days; i++) {
            bounds[i] = cal.getTimeInMillis();
            cal.add(Calendar.DAY_OF_YEAR, 1);
        }

        try (Cursor c = getReadableDatabase().query(TABLE, new String[]{COL_START, COL_DISTANCE}, COL_START + " >= ?",
                new String[]{String.valueOf(bounds[0])}, null, null, null)) {
            while (c.moveToNext()) {
                long t = c.getLong(0);
                double d = c.getDouble(1);
                for (int i = 0; i < days; i++) {
                    if (t >= bounds[i] && t < bounds[i + 1]) {
                        result[i] += d;
                        break;
                    }
                }
            }
        }
        return result;
    }
}