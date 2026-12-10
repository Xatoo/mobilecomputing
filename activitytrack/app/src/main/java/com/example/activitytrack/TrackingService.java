package com.example.activitytrack;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import androidx.core.app.NotificationCompat;

public class TrackingService extends Service implements SensorEventListener, LocationListener {

    public static final String ACTION_START = "com.example.activitytrack.START";
    public static final String ACTION_STOP = "com.example.activitytrack.STOP";
    public static final String ACTION_UPDATE = "com.example.activitytrack.UPDATE";
    public static final String EXTRA_TYPE = "type";
    public static final String EXTRA_SECONDS = "seconds";
    public static final String EXTRA_STEPS = "steps";
    public static final String EXTRA_DISTANCE = "distance";
    public static final String EXTRA_FINISHED = "finished";
    public static final String EXTRA_ESTIMATED = "estimated";
    public static boolean running = false;

    private static final String TAG = "TrackingService";
    private static final String CHANNEL_ID = "tracking";
    private static final int NOTIF_ID = 1;

    private SensorManager sensorManager;
    private LocationManager locationManager;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private String type = "Walking";
    private long startWallTime;
    private long startElapsed;
    private int steps = 0;
    private float baseSteps = -1;

    private boolean sensorSteps = false; // true if sensor sends a value
    private double distance = 0;
    private Location lastLocation = null;
    private double stepLength = 0.75; // average distance of a step (0,75 meter/step)


    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            broadcastState(false);
            handler.postDelayed(this, 1000);
        }
    };

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) {
            stopSelf();
            return START_NOT_STICKY;
        }
        if (ACTION_STOP.equals(intent.getAction())) {
            finishTracking();
        } else if (!running) {
            startTracking(intent.getStringExtra(EXTRA_TYPE));
        }
        return START_NOT_STICKY;
    }

    private void startTracking(String activityType) {
        if (activityType != null) {
            type = activityType;
        }
        stepLength = new UserSettings(this).stepLength("Running".equals(type));
        running = true;
        startWallTime = System.currentTimeMillis();
        startElapsed = SystemClock.elapsedRealtime();
        steps = 0;
        baseSteps = -1;
        sensorSteps = false;
        distance = 0;
        lastLocation = null;



        createChannel();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIF_ID, buildNotification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION);
        } else {
            startForeground(NOTIF_ID, buildNotification());
        }


        // step sensor (stay at 0 if cycling is detected)
        if (!"Cycling".equals(type)) {
            sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);
            Sensor stepSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER);
            if (stepSensor != null) {
                sensorManager.registerListener(this, stepSensor, SensorManager.SENSOR_DELAY_UI);
            } else {
                Log.w(TAG, "No step counter sensor on this device");
            }
        }

        // GPS
        locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);
        try {
            locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 2000, 2, this);
        } catch (SecurityException e) {
            Log.e(TAG, "Location permission missing", e);
        }

        handler.post(ticker);
    }

    private void finishTracking() {
        if (!running) {
            stopSelf();
            return;
        }
        long seconds = elapsedSeconds();
        handler.removeCallbacks(ticker);
        if (sensorManager != null){
            sensorManager.unregisterListener(this);
        }
        if (locationManager != null){
            locationManager.removeUpdates(this);
        }

        // we save the activity
        new ActivityDbHelper(this).insert(new ActivityRecord(0, type, startWallTime, seconds,
                steps, distance));


        running = false;
        broadcastState(true);
        stopForeground(STOP_FOREGROUND_REMOVE);
        stopSelf();
    }

    private long elapsedSeconds() {
        return (SystemClock.elapsedRealtime() - startElapsed) / 1000;
    }

    private void broadcastState(boolean finished) {
        Intent i = new Intent(ACTION_UPDATE);
        i.setPackage(getPackageName());
        i.putExtra(EXTRA_TYPE, type);
        i.putExtra(EXTRA_SECONDS, elapsedSeconds());
        i.putExtra(EXTRA_STEPS, steps);
        i.putExtra(EXTRA_DISTANCE, distance);
        i.putExtra(EXTRA_ESTIMATED, !sensorSteps);
        i.putExtra(EXTRA_FINISHED, finished);
        sendBroadcast(i);
    }

    private void createChannel() {
        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID, "Activity tracking", NotificationManager.IMPORTANCE_LOW);
        getSystemService(NotificationManager.class).createNotificationChannel(channel);
    }

    private Notification buildNotification() {
        Intent open = new Intent(this, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(this, 0, open,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("ActivityTrack")
                .setContentText("Tracking your activity...")
                .setSmallIcon(android.R.drawable.ic_menu_mylocation)
                .setContentIntent(pi)
                .setOngoing(true)
                .build();
    }

    // step sensor
    @Override
    public void onSensorChanged(SensorEvent event) {
        float total = event.values[0];
        if (baseSteps < 0) {
            baseSteps = total;
        }
        steps = (int) (total - baseSteps);
        sensorSteps = true;
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {}

    //
    @Override
    public void onLocationChanged(Location location) {
        if (location.hasAccuracy() && location.getAccuracy() > 25) return; // position trop imprécise
        if (lastLocation != null) {
            distance += lastLocation.distanceTo(location);
        }
        lastLocation = location;

        // Fallback : if no sensor we estimate the steps
        if (!sensorSteps && !"Cycling".equals(type)) {
            steps = (int) (distance / stepLength);
        }
    }

    @Override
    public void onStatusChanged(String provider, int status, Bundle extras) {}

    @Override
    public void onProviderEnabled(String provider) {}

    @Override
    public void onProviderDisabled(String provider) {}

    @Override
    public void onDestroy() {
        handler.removeCallbacks(ticker);
        if (sensorManager != null) {
            sensorManager.unregisterListener(this);
        }
        if (locationManager != null) {
            locationManager.removeUpdates(this);
        }
        running = false;
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}