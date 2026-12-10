package com.example.activitytrack;

import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class StatsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_stats);

        ActivityDbHelper db = new ActivityDbHelper(this);
        long weekAgo = System.currentTimeMillis() - 7L*24*3600*1000;

        ((TextView) findViewById(R.id.tvWeek)).setText(block(db.getTotals(weekAgo)));
        ((TextView) findViewById(R.id.tvAll)).setText(block(db.getTotals(0)));
        ((TextView) findViewById(R.id.tvTypes)).setText(byType(db, "Walking") + "\n" + byType(db, "Running") + "\n" + byType(db, "Cycling"));

        // step daoly goal (défined in Settings)
        Calendar midnight = Calendar.getInstance();
        midnight.set(Calendar.HOUR_OF_DAY, 0);
        midnight.set(Calendar.MINUTE, 0);
        midnight.set(Calendar.SECOND, 0);
        midnight.set(Calendar.MILLISECOND, 0);
        int todaySteps = (int) db.getTotals(midnight.getTimeInMillis())[2];
        int goal = new UserSettings(this).getDailyGoal();
        int percent = Math.min(100, todaySteps * 100 / goal);
        ((TextView) findViewById(R.id.tvGoal)).setText(todaySteps + " / " + goal + " steps (" + percent + "%)");
        ((ProgressBar) findViewById(R.id.pbGoal)).setProgress(percent);

        // Graphic: distance per day on the last 7 day
        double[] daily = db.getDailyDistances(7);
        String[] labels = new String[7];
        SimpleDateFormat fmt = new SimpleDateFormat("EEE", Locale.getDefault());
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_YEAR, -(6));
        for (int i = 0; i < 7; i++) {
            labels[i] = fmt.format(cal.getTime());
            cal.add(Calendar.DAY_OF_YEAR, 1);
        }
        ((BarChartView) findViewById(R.id.barChart)).setData(daily, labels);
    }

    public void goBack(View view) {

        finish();
    }

    private String block(double[] t) {
        int count = (int) t[0];
        double distance = t[1];
        int steps = (int) t[2];
        long seconds = (long) t[3];
        return "Activities: " + count+ "\nDistance: " + Format.distance(distance) + "\nSteps: " + steps
                + "\nTotal time: " + Format.duration(seconds) + "\nAverage speed: " + (seconds > 0 ? Format.speed(distance, seconds) : "-");
    }

    private String byType(ActivityDbHelper db, String type) {
        double[] t = db.getTotals(0, type);
        return Format.icon(type) + "  " + type + ": " + (int) t[0] + " activities, " + Format.distance(t[1]);
    }
}