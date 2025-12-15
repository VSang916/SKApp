package com.example.fittrack;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.location.Location;
import android.os.Build;
import android.os.IBinder;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;

import com.example.fittrack.database.AppDatabase;
import com.example.fittrack.database.DailyDistance;
import com.example.fittrack.database.DailyDistanceDao;
import com.google.android.gms.location.*;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class LocationService extends Service {

    private static final String CHANNEL_ID = "fittrack_channel";
    private FusedLocationProviderClient fusedLocationClient;
    private LocationRequest locationRequest;
    private LocationCallback locationCallback;

    private Location lastLocation;
    private float totalDistance = 0f;

    private DailyDistanceDao dailyDistanceDao;

    @Override
    public void onCreate() {
        super.onCreate();

        dailyDistanceDao = AppDatabase.getInstance(this).dailyDistanceDao();
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        createLocationRequest();
        startForegroundService();

        locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(@NonNull LocationResult result) {
                for (Location loc : result.getLocations()) {
                    updateDistance(loc);
                }
            }
        };

        startLocationUpdates();
    }

    private void createLocationRequest() {
        locationRequest = new LocationRequest.Builder(2000)
                .setMinUpdateIntervalMillis(1000)
                .setPriority(Priority.PRIORITY_HIGH_ACCURACY)
                .build();
    }

    private void startForegroundService() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID, "FitTrack Location", NotificationManager.IMPORTANCE_LOW);
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) manager.createNotificationChannel(channel);
        }

        Intent intent = new Intent(this, MainActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(this, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification notification = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("FitTrack đang theo dõi vị trí")
                .setContentText("Ứng dụng đo quãng đường hoạt động")
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentIntent(pendingIntent)
                .build();

        startForeground(1, notification);
    }

    private void startLocationUpdates() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
                checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) !=
                        android.content.pm.PackageManager.PERMISSION_GRANTED) return;

        fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, null);
    }

    private void updateDistance(Location newLoc) {
        if (lastLocation != null) {
            float meters = lastLocation.distanceTo(newLoc);
            if (meters > 0.5f) totalDistance += meters;
        }

        lastLocation = newLoc;

        saveDistanceToDatabaseToday(totalDistance);
    }

    private void saveDistanceToDatabaseToday(float totalMeters) {
        new Thread(() -> {
            String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
            float km = totalMeters / 1000f;
            DailyDistance record = dailyDistanceDao.getByDate(today);
            if (record == null) {
                record = new DailyDistance(today, km);
                dailyDistanceDao.insert(record);
            } else {
                record.distanceKm = km;
                dailyDistanceDao.update(record);
            }
        }).start();
    }

    @Override
    public IBinder onBind(Intent intent) { return null; }

    @Override
    public void onDestroy() {
        super.onDestroy();
        fusedLocationClient.removeLocationUpdates(locationCallback);
    }
}
