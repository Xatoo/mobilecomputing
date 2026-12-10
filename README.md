# ActivityTrack

Mobile Computing project, CY Cergy Paris University
Github Link : https://github.com/Xatoo/mobilecomputing
## Author

| Name | E-mail |
|------|--------|
| [Hugo DELHELLE] | [hugo.delhelle@etu.cyu.fr] |


## 1. Description

ActivityTrack is an Android application that lets users monitor their physical activities (walking and running). It uses the smartphone sensors and GPS to track the **number of steps**, the **distance** and the **duration** of an activity. The tracking runs in a **foreground background service**, so it continues when the screen is locked or when the app is not visible. The app stores every activity locally and provides an **activity history** and **statistics** (totals, averages, distance per day over the last 7 days, daily step goal).

This project corresponds to the subject *"An activity tracking app"* from the course project proposals.

**Screenshots:**

## Main page

 ![Main page](screenshot/accueil.png)


 ## History

 ![History](screenshot/historique.png)


 ## Stats

 ![Stats](screenshot/stat.png)


 ## Settings

 ![Settings](screenshot/settings.png)

## 2. Features

- Choose the activity type (Walking / Running /Cycling), then start and stop the tracking.
- Live display of duration, steps (or speed if you select cylcing) and distance.
- Tracking continues in the background (foreground service with a notification).
- Activities saved in a local SQLite database.
- History list with details and deletion of an activity.
- Statistics: totals for the last 7 days and for all time, daily step goal progress, bar chart of the distance per day.
- User settings: name, height and daily step goal.
- Fallback when the device has no step sensor: steps are estimated from the GPS distance.

## 3. Activities

| Activity | Role |
|----------|------|
| `MainActivity` | Home screen. Activity type selection, Start/Stop, live statistics. Entry point to the other screens. |
| `HistoryActivity` | List of saved activities (`ListView` with a custom adapter). Tap for details, trash button to delete. |
| `StatsActivity` | Totals (last 7 days / all time), daily goal progress bar and a bar chart (custom `BarChartView`). |
| `SettingsActivity` | User name, height and daily step goal, saved in `SharedPreferences`. |

## 4. Intents

- **Explicit intents** from `MainActivity` to `HistoryActivity`, `StatsActivity` and `SettingsActivity` (`startActivity`).
- **Commands to the service**: `startForegroundService` with action `ACTION_START` and extra `type`; `startService` with action `ACTION_STOP`.
- **Broadcast intent** `ACTION_UPDATE` sent by the service every second (restricted to the app package with `setPackage`). Extras: `seconds`, `steps`, `distance`, `finished`, `estimated`. Received by a `BroadcastReceiver` registered in `MainActivity` (flag `RECEIVER_NOT_EXPORTED`).
- **PendingIntent** attached to the service notification, to reopen `MainActivity`.
- **Runtime permission requests** using `ActivityResultContracts.RequestMultiplePermissions`.

## 5. Background services and threads

- `TrackingService` is a **foreground service** (type `location`) with a notification channel. It is started when the user presses Start and stopped when the user presses Stop.
- Inside the service, a `Handler` on the main looper runs a ticker every second that broadcasts the current state. Sensor and location callbacks are delivered on the service's main thread.
- When the activity is stopped, the service unregisters the sensor and location listeners and saves the activity in SQLite (activities shorter than 5 seconds are ignored).
- A static flag `TrackingService.running` lets the UI resynchronize with the service state.

## 6. Sensors used

- **Step counter** (`Sensor.TYPE_STEP_COUNTER`): returns the total steps since reboot, so the first value received is used as a baseline.
- **GPS** (`LocationManager`, `GPS_PROVIDER`, updates every 2 seconds / 2 meters): the distance is the sum of the distances between successive positions (`Location.distanceTo`). Positions with an accuracy worse than 25 m are ignored.
- **Fallback**: if the device has no step counter, or if it does not deliver any value, steps are estimated as `distance / step length`. The step length is derived from the user's height (approximately 0.415 x height when walking and 0.65 x height when running). The UI shows a `≈` sign when the steps are estimated.

## 7. Permissions

| Permission | Why |
|------------|-----|
| `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION` | GPS location|
| `ACTIVITY_RECOGNITION` | Step counter  |
| `POST_NOTIFICATIONS` | Service notification  |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_LOCATION` | Tracking in the background |

## 8. Activity life-cycle management

- The tracking itself lives in the service, **independent of the activities**: it survives screen lock, the app going to the background and the activity being recreated (e.g. rotation).
- `MainActivity` registers its `BroadcastReceiver` in `onStart` and unregisters it in `onStop` (no leak, no updates while not visible). In `onResume` it resynchronizes the Start/Stop button with the service state, and the next broadcast (less than 1 second later) refreshes the displayed values.
- `HistoryActivity` reloads its data in `onResume`.
- The service releases the sensor and the location updates when the tracking finishes and in `onDestroy`.
- The notification keeps the process alive and brings the user back to the app.

## 9. Data storage

**SQLite** (`ActivityDbHelper`), table `TABLE_ACTIVITIES`:

| Column | Type | Description |
|--------|------|-------------|
| `ID` | INTEGER PRIMARY KEY AUTOINCREMENT | Identifier |
| `TYPE` | TEXT | `Walking` or `Running` |
| `START_TIME` | INTEGER | Start time (ms since epoch) |
| `DURATION` | INTEGER | Duration in seconds |
| `STEPS` | INTEGER | Steps (measured or estimated) |
| `DISTANCE` | REAL | Distance in meters |

**SharedPreferences** (`UserSettings`): `name`, `height_cm`, `daily_goal`.

## 10. Project structure

```
app/src/main/java/com/example/activitytrack/
  MainActivity.java       home screen and live tracking UI
  HistoryActivity.java    history list
  StatsActivity.java      statistics and chart
  SettingsActivity.java   user settings
  TrackingService.java    foreground service (sensors, GPS, timer)
  ActivityDbHelper.java   SQLite access
  ActivityRecord.java     model of a saved activity
  UserSettings.java       SharedPreferences wrapper
  BarChartView.java       custom bar for chart
  Format.java             duration / distance formatting
app/src/main/res/layout/
  activity_main.xml, 
  activity_history.xml, 
  item_activity.xml,
  activity_stats.xml, 
  activity_settings.xml
```

## 11. How to build and run

1. Open the project with Android Studio and let Gradle sync.
2. Minimum SDK: API 29. Language: Java.
3. Run on an emulator or on a real device and accept the permissions when pressing Start.

## 12. Testing

- **Distance / duration**: on the emulator, use *Extended controls > Location > Routes* to play a route.
- **Steps**: the real step counter should be tested on a physical device. On the emulator, the fallback estimation is used.
- **Background**: start an activity, lock the screen or open another app, then come back: the values keep increasing.

## 13. Known limitations

- Estimated steps are approximate.
- No pause function

