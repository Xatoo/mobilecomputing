package com.example.activitytrack;

import android.Manifest;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.RadioButton;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import java.util.ArrayList;
import java.util.List;


public class MainActivity extends AppCompatActivity {

    private TextView tvTime, tvSteps, tvDistance, tvGreeting;
    private Button btnStartStop;
    private RadioButton rbWalk, rbRun, rbCycle;
    private boolean tracking = false;
    private ActivityResultLauncher<String[]> permissionLauncher;


    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            long seconds = intent.getLongExtra(TrackingService.EXTRA_SECONDS, 0);
            int steps = intent.getIntExtra(TrackingService.EXTRA_STEPS, 0);
            double distance = intent.getDoubleExtra(TrackingService.EXTRA_DISTANCE, 0);
            boolean estimated = intent.getBooleanExtra(TrackingService.EXTRA_ESTIMATED, false);
            String type = intent.getStringExtra(TrackingService.EXTRA_TYPE);
            if (type != null) {
                selectType(type);
            }
            showStats(seconds, steps, distance, estimated, type);

            if (intent.getBooleanExtra(TrackingService.EXTRA_FINISHED, false)) {
                setRunningUi(false);
                Toast.makeText(context, "Activity saved", Toast.LENGTH_SHORT).show();
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tvTime = findViewById(R.id.tvTime);
        tvSteps = findViewById(R.id.tvSteps);
        tvDistance = findViewById(R.id.tvDistance);
        btnStartStop = findViewById(R.id.btnStartStop);
        rbWalk = findViewById(R.id.rbWalk);
        rbRun = findViewById(R.id.rbRun);
        tvGreeting = findViewById(R.id.tvGreeting);
        rbCycle = findViewById(R.id.rbCycle);

        permissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                    boolean locationOk = ContextCompat.checkSelfPermission(this,
                            Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
                    if (locationOk) {
                        startTracking();
                    } else {
                        Toast.makeText(this, "Location permission is required", Toast.LENGTH_LONG).show();
                    }
                });
    }

    @Override
    protected void onStart() {
        super.onStart();
        ContextCompat.registerReceiver(this, receiver,
                new IntentFilter(TrackingService.ACTION_UPDATE),
                ContextCompat.RECEIVER_NOT_EXPORTED);
    }

    @Override
    protected void onResume() {
        super.onResume();
        setRunningUi(TrackingService.running); // resynchronise si le service tourne déjà
        String name = new UserSettings(this).getName();
        tvGreeting.setText(name.isEmpty() ? "Set your name in Settings" : "Hello, " + name + "!");
    }

    @Override
    protected void onStop() {
        super.onStop();
        unregisterReceiver(receiver);
    }

    public void toggle(View view) {
        if (tracking) {
            stopTracking();
        } else {
            startWithPermissions();
        }
    }

    private String[] requiredPermissions() {
        List<String> p = new ArrayList<>();
        p.add(Manifest.permission.ACCESS_FINE_LOCATION);
        p.add(Manifest.permission.ACCESS_COARSE_LOCATION);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            p.add(Manifest.permission.ACTIVITY_RECOGNITION);
        }
        if (Build.VERSION.SDK_INT >= 33) {
            p.add(Manifest.permission.POST_NOTIFICATIONS);
        }
        return p.toArray(new String[0]);
    }

    private void startWithPermissions() {
        List<String> missing = new ArrayList<>();
        for (String p : requiredPermissions()) {
            if (ContextCompat.checkSelfPermission(this, p) != PackageManager.PERMISSION_GRANTED) {
                missing.add(p);
            }
        }
        if (missing.isEmpty()) {
            startTracking();
        } else {
            permissionLauncher.launch(missing.toArray(new String[0]));
        }
    }

    private void startTracking() {
        String type = rbRun.isChecked() ? "Running" : rbCycle.isChecked() ? "Cycling" : "Walking";
        Intent intent = new Intent(this, TrackingService.class);
        intent.setAction(TrackingService.ACTION_START);
        intent.putExtra(TrackingService.EXTRA_TYPE, type);
        ContextCompat.startForegroundService(this, intent);
        showStats(0, 0, 0, false, type);
        setRunningUi(true);
    }

    private void stopTracking() {
        Intent intent = new Intent(this, TrackingService.class);
        intent.setAction(TrackingService.ACTION_STOP);
        startService(intent);
    }

    private void setRunningUi(boolean running) {
        tracking = running;
        btnStartStop.setText(running ? "Stop" : "Start");
        rbWalk.setEnabled(!running);
        rbRun.setEnabled(!running);
        rbCycle.setEnabled(!running);
    }

    private void showStats(long seconds, int steps, double distance, boolean estimated, String type) {
        tvTime.setText(Format.duration(seconds));
        tvDistance.setText(Format.distance(distance));
        if ("Cycling".equals(type)) {
            tvSteps.setText(Format.speed(distance, seconds)); // average speed in clycling
        } else {
            tvSteps.setText((estimated ? "=" : "") + steps + " steps");
        }
    }


    private void selectType(String type) {
        if ("Running".equals(type)) {
            rbRun.setChecked(true);
        }
        else if ("Cycling".equals(type)) {
            rbCycle.setChecked(true);
        }
        else {
            rbWalk.setChecked(true);
        }
    }

    public void openStats(View view) {
        startActivity(new Intent(this, StatsActivity.class));
    }

    public void openSettings(View view) {
        startActivity(new Intent(this, SettingsActivity.class));
    }
}