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
import java.util.Date;
import java.util.Locale;

public class TrackingService extends Service {

    private static final String CHANNEL_ID = "tracking_channel";

    private FusedLocationProviderClient locationClient;
    private Location lastLocation;
    private float totalMeters = 0f;

    private SharedPreferences pref;
    private DailyDistanceDao dao;

    @Override
    public void onCreate() {
        super.onCreate();

        pref = getSharedPreferences("home_data", MODE_PRIVATE);
        dao = AppDatabase.getInstance(this).dailyDistanceDao();

        // ✅ reset nếu sang ngày mới
        String savedDate = pref.getString("saved_date", "");
        String today = today();
        if (!today.equals(savedDate)) {
            totalMeters = 0f;
            lastLocation = null;
            pref.edit()
                    .putFloat("total_distance", 0f)
                    .putString("saved_date", today)
                    .apply();
        } else {
            totalMeters = pref.getFloat("total_distance", 0f);
        }

        locationClient = LocationServices.getFusedLocationProviderClient(this);

        startForeground(1, createNotification());
        startLocationUpdates();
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
        new DailyGoalManager(this)
                .updateTodayDistance(totalMeters / 1000f);
    }

    private void saveLocal() {
        pref.edit()
                .putFloat("total_distance", totalMeters)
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
}
