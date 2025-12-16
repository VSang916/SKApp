package com.example.fittrack.service;

import android.Manifest;
import android.app.*;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Build;
import android.os.IBinder;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;

import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;

import com.example.fittrack.R;
import com.example.fittrack.database.AppDatabase;
import com.example.fittrack.database.DailyDistance;
import com.example.fittrack.database.DailyDistanceDao;
import com.example.fittrack.database.DailyGoalManager;
import com.google.android.gms.location.*;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class TrackingService extends Service implements SensorEventListener {

    private static final String CHANNEL_ID = "tracking_channel";

    private FusedLocationProviderClient locationClient;
    private Location lastLocation;
    private float totalMeters = 0f;
    private float stepBase = -1f;
    private int totalSteps = 0;

    private SharedPreferences pref;
    private DailyDistanceDao dao;
    private SensorManager sensorManager;
    private Sensor stepCounter;

    @Override
    public void onCreate() {
        super.onCreate();

        pref = getSharedPreferences("home_data", MODE_PRIVATE);
        dao = AppDatabase.getInstance(this).dailyDistanceDao();
        sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);
        stepCounter = sensorManager != null
                ? sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
                : null;

        locationClient = LocationServices.getFusedLocationProviderClient(this);

        startForeground(1, createNotification());
        startLocationUpdates();
        startStepCounter();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && intent.getBooleanExtra("start_tracking", false)) {
            // Lấy baseline từ session trước để tính increment
            float sessionStartDistance = pref.getFloat("session_start_distance", 0f);
            int sessionStartSteps = pref.getInt("session_start_steps", 0);
            
            // Reset lastLocation và stepBase cho session mới
            lastLocation = null;
            stepBase = -1f;
            
            // Giữ nguyên tổng quãng đường và bước (cộng dồn)
            totalMeters = pref.getFloat("total_distance", 0f);
            totalSteps = pref.getInt("total_steps", 0);
            
            // Reset path_points cho session mới (nhưng giữ all_session_paths)
            pref.edit()
                    .putString("path_points", "[]")
                    .putString("last_lat", "")
                    .putString("last_lng", "")
                    .apply();
        } else {
            // Load existing data nếu đang tracking
            boolean isTracking = pref.getBoolean("is_tracking", false);
            if (isTracking) {
                totalMeters = pref.getFloat("total_distance", 0f);
                totalSteps = pref.getInt("total_steps", 0);
                stepBase = pref.getFloat("step_base", -1f);
            }
        }
        return START_STICKY;
    }

    private Notification createNotification() {
        NotificationManager manager =
                (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Tracking Service",
                    NotificationManager.IMPORTANCE_LOW
            );
            manager.createNotificationChannel(channel);
        }

        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("FitTrack")
                .setContentText("Đang theo dõi quãng đường…")
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setOngoing(true)
                .build();
    }

    private void startLocationUpdates() {
        if (ActivityCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_FINE_LOCATION
        ) != PackageManager.PERMISSION_GRANTED) return;

        LocationRequest request = new LocationRequest.Builder(3000)
                .setMinUpdateIntervalMillis(2000)
                .setPriority(Priority.PRIORITY_HIGH_ACCURACY)
                .build();

        locationClient.requestLocationUpdates(
                request,
                callback,
                null
        );
    }

    private final LocationCallback callback = new LocationCallback() {
        @Override
        public void onLocationResult(LocationResult result) {
            for (Location loc : result.getLocations()) {
                handleLocation(loc);
            }
        }
    };

    private void handleLocation(Location loc) {
        // Chỉ tracking khi có flag is_tracking = true
        boolean isTracking = pref.getBoolean("is_tracking", false);
        if (!isTracking) {
            lastLocation = loc; // Cập nhật vị trí nhưng không tính quãng đường
            return;
        }

        if (loc.getAccuracy() > 30f) return; // ❌ GPS kém

        if (lastLocation != null) {
            float d = lastLocation.distanceTo(loc);

            // ❌ CHẶN GPS JUMP
            if (d < 0.5f || d > 50f) {
                lastLocation = loc;
                return;
            }

            totalMeters += d;
        }

        lastLocation = loc;

        saveLocal();
        saveDatabase();
        savePathPoint(loc);
        new DailyGoalManager(this)
                .updateTodayDistance(totalMeters / 1000f);
    }

    private void saveLocal() {
        pref.edit()
                .putFloat("total_distance", totalMeters)
                .putInt("total_steps", totalSteps)
                .putFloat("step_base", stepBase)
                .putString("saved_date", today())
                .apply();
    }

    private void saveDatabase() {
        new Thread(() -> {
            String t = today();
            float km = totalMeters / 1000f;
            DailyDistance r = dao.getByDate(t);
            if (r == null) dao.insert(new DailyDistance(t, km));
            else {
                r.distanceKm = km;
                dao.update(r);
            }
        }).start();
    }

    private String today() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                .format(new Date());
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    // ===== STEP COUNTER =====
    private void startStepCounter() {
        if (stepCounter != null) {
            sensorManager.registerListener(
                    this,
                    stepCounter,
                    SensorManager.SENSOR_DELAY_NORMAL
            );
        }
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() == Sensor.TYPE_STEP_COUNTER) {
            // Chỉ đếm bước khi đang tracking
            boolean isTracking = pref.getBoolean("is_tracking", false);
            if (!isTracking) {
                // Reset base khi không tracking
                stepBase = -1f;
                return;
            }

            float current = event.values[0];
            if (stepBase < 0f) {
                // Lần đầu trong session này: lưu giá trị hiện tại làm base
                stepBase = current;
                // Lấy tổng bước hiện có (từ các session trước)
                totalSteps = pref.getInt("total_steps", 0);
            }
            
            // Tính số bước mới trong session này
            int sessionSteps = Math.max(0, Math.round(current - stepBase));
            // Cộng dồn vào tổng
            int existingTotal = pref.getInt("total_steps", 0);
            totalSteps = existingTotal + sessionSteps;
            
            saveLocal();
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {}

    // ===== PATH SAVE (for map polyline) =====
    private void savePathPoint(Location loc) {
        try {
            String json = pref.getString("path_points", "[]");
            List<double[]> pts = new ArrayList<>();
            // simple parse
            String trimmed = json.replace("[[", "").replace("]]", "");
            if (!trimmed.trim().isEmpty()) {
                String[] pairs = trimmed.split("\\],\\[");
                for (String p : pairs) {
                    String[] xy = p.split(",");
                    if (xy.length == 2) {
                        pts.add(new double[]{
                                Double.parseDouble(xy[0]),
                                Double.parseDouble(xy[1])
                        });
                    }
                }
            }
            pts.add(new double[]{loc.getLatitude(), loc.getLongitude()});
            // giới hạn tối đa 500 điểm để tránh phình pref
            if (pts.size() > 500) {
                pts = pts.subList(pts.size() - 500, pts.size());
            }
            StringBuilder sb = new StringBuilder("[");
            for (int i = 0; i < pts.size(); i++) {
                double[] p = pts.get(i);
                sb.append("[").append(p[0]).append(",").append(p[1]).append("]");
                if (i < pts.size() - 1) sb.append(",");
            }
            sb.append("]");

            pref.edit()
                    .putString("path_points", sb.toString())
                    .putString("last_lat", String.valueOf(loc.getLatitude()))
                    .putString("last_lng", String.valueOf(loc.getLongitude()))
                    .apply();
        } catch (Exception ignored) {}
    }
}
