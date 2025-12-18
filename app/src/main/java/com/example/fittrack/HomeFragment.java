package com.example.fittrack;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import com.example.fittrack.service.TrackingService;
import com.google.android.gms.maps.*;
import com.google.android.gms.maps.model.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class HomeFragment extends Fragment implements OnMapReadyCallback {

    private TextView tvDistance, tvSteps, tvDuration, tvCalories, tvPace, tvGoal;
    private ProgressBar progressDuration;
    private Button btnStart, btnPause, btnStop;
    private MapView mapView;
    private GoogleMap googleMap;

    private SharedPreferences pref;
    private Handler handler;
    private Runnable timerRunnable;
    private long startTime = 0;
    private long pausedTime = 0;
    private boolean isTracking = false;
    private boolean isPaused = false;
    private int targetMinutes = 0; // Mục tiêu thời gian (phút)

    // Calo tính theo công thức: 0.63 * cân nặng (kg) * quãng đường (km)
    private static final float CALORIES_PER_KG_PER_KM = 0.63f;

    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            ViewGroup container,
            Bundle savedInstanceState
    ) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);

        tvDistance = view.findViewById(R.id.tv_distance);
        tvSteps = view.findViewById(R.id.tv_steps);
        tvDuration = view.findViewById(R.id.tv_duration);
        tvCalories = view.findViewById(R.id.tv_calories);
        tvPace = view.findViewById(R.id.tv_pace);
        tvGoal = view.findViewById(R.id.tv_goal);
        progressDuration = view.findViewById(R.id.progress_duration);
        btnStart = view.findViewById(R.id.btn_start);
        btnPause = view.findViewById(R.id.btn_pause);
        btnStop = view.findViewById(R.id.btn_stop);

        pref = requireContext()
                .getSharedPreferences("home_data", Context.MODE_PRIVATE);

        mapView = view.findViewById(R.id.mapView);
        mapView.onCreate(savedInstanceState);
        mapView.getMapAsync(this);

        handler = new Handler(Looper.getMainLooper());

        setupButtons();
        setupGoalClick();
        loadInitialData();

        return view;
    }

    private void setupButtons() {
        btnStart.setOnClickListener(v -> startTracking());
        btnPause.setOnClickListener(v -> pauseTracking());
        btnStop.setOnClickListener(v -> stopTracking());
    }

    private void setupGoalClick() {
        tvGoal.setOnClickListener(v -> showGoalDialog());
    }

    private void showGoalDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        builder.setTitle("Đặt mục tiêu thời gian");

        final EditText input = new EditText(requireContext());
        input.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        input.setHint("Nhập số phút (ví dụ: 75)");
        input.setText(String.valueOf(targetMinutes));
        builder.setView(input);

        builder.setPositiveButton("Lưu", (dialog, which) -> {
            try {
                int minutes = Integer.parseInt(input.getText().toString());
                targetMinutes = Math.max(0, minutes);
                pref.edit().putInt("target_minutes", targetMinutes).apply();
                updateGoalText();
                progressDuration.setMax(targetMinutes);
            } catch (Exception e) {
                // Invalid input, keep current value
            }
        });

        builder.setNegativeButton("Hủy", (dialog, which) -> dialog.cancel());
        builder.show();
    }

    private void updateGoalText() {
        if (targetMinutes == 0) {
            tvGoal.setText("Mục tiêu: 0 min");
        } else {
            int hours = targetMinutes / 60;
            int mins = targetMinutes % 60;
            if (hours > 0) {
                tvGoal.setText(String.format(Locale.US, "Mục tiêu: %dh %d min", hours, mins));
            } else {
                tvGoal.setText(String.format(Locale.US, "Mục tiêu: %d min", mins));
            }
        }
    }

    private void startTracking() {
        isTracking = true;
        isPaused = false;
        
        // Reset về 0 cho session mới
        pref.edit()
                .putFloat("total_distance", 0f) // Reset quãng đường về 0
                .putInt("total_steps", 0)      // Reset bước chân về 0
                .putString("path_points", "[]") // Reset đường đi
                .putString("last_lat", "")
                .putString("last_lng", "")
                .putBoolean("is_tracking", true)
                .putLong("start_time", System.currentTimeMillis())
                .apply();

        startTime = System.currentTimeMillis() - pausedTime;
        pausedTime = 0;

        // Start service with tracking flag
        Intent serviceIntent = new Intent(requireContext(), TrackingService.class);
        serviceIntent.putExtra("start_tracking", true);
        requireContext().startService(serviceIntent);

        updateUI();
        startTimer();
    }

    private void pauseTracking() {
        isPaused = true;
        pausedTime = System.currentTimeMillis() - startTime;

        pref.edit()
                .putBoolean("is_tracking", false)
                .apply();

        updateUI();
        stopTimer();
    }

    private void stopTracking() {
        isTracking = false;
        isPaused = false;
        
        // Lấy quãng đường của session hiện tại (đơn vị: mét)
        float sessionDistanceMeters = pref.getFloat("total_distance", 0f);
        float sessionDistanceKm = sessionDistanceMeters / 1000f; // Chuyển sang km
        
        // Lưu đường hiện tại vào danh sách tất cả các session
        String currentPathJson = pref.getString("path_points", "[]");
        String allPathsJson = pref.getString("all_session_paths", "[]");
        
        if (!currentPathJson.equals("[]")) {
            // Thêm đường hiện tại vào danh sách
            if (allPathsJson.equals("[]")) {
                allPathsJson = "[" + currentPathJson + "]";
            } else {
                allPathsJson = allPathsJson.substring(0, allPathsJson.length() - 1) + "," + currentPathJson + "]";
            }
            pref.edit().putString("all_session_paths", allPathsJson).apply();
        }
        
        // Reset tất cả dữ liệu session về 0
        pref.edit()
                .putBoolean("is_tracking", false)
                .putLong("start_time", 0)
                .putFloat("total_distance", 0f) // Reset về 0
                .putInt("total_steps", 0)       // Reset về 0
                .putString("path_points", "[]")
                .putString("last_lat", "")
                .putString("last_lng", "")
                .apply();

        startTime = 0;
        pausedTime = 0;

        // Lưu quãng đường vào DB theo ngày (cộng dồn)
        saveWorkoutToDatabase(sessionDistanceKm);

        updateUI();
        stopTimer();
        
        // Update map để hiển thị tất cả các đường đã chạy
        if (googleMap != null) {
            updateMap();
        }
    }

    private void startTimer() {
        timerRunnable = new Runnable() {
            @Override
            public void run() {
                if (isTracking && !isPaused) {
                    updateStats();
                }
                handler.postDelayed(this, 1000);
            }
        };
        handler.post(timerRunnable);
    }

    private void stopTimer() {
        if (timerRunnable != null) {
            handler.removeCallbacks(timerRunnable);
        }
    }

    private void updateStats() {
        long elapsed = System.currentTimeMillis() - startTime;
        updateDuration(elapsed);

        float meters = pref.getFloat("total_distance", 0f);
        float km = meters / 1000f;
        updateDistance(km);

        int steps = pref.getInt("total_steps", 0);
        tvSteps.setText(String.valueOf(steps));

        // Tính Calo: 0.63 * cân nặng (kg) * quãng đường (km)
        // Lấy cân nặng từ user input, mặc định 70kg nếu chưa có
        com.example.fittrack.database.WeightLossPlanManager planManager = 
                new com.example.fittrack.database.WeightLossPlanManager(requireContext());
        float weight = planManager.getCurrentWeight();
        if (weight <= 0) weight = 70f; // Default
        
        float calories = CALORIES_PER_KG_PER_KM * weight * km;
        tvCalories.setText(String.format(Locale.US, "%.0f kcal", calories));

        // Tính Nhịp độ: phút/km
        if (km > 0 && elapsed > 0) {
            float minutes = elapsed / 60000f;
            float paceMinPerKm = minutes / km;
            int min = (int) paceMinPerKm;
            int sec = (int) ((paceMinPerKm - min) * 60);
            tvPace.setText(String.format(Locale.US, "%02d:%02d", min, sec));
        } else {
            tvPace.setText("--:--");
        }

        // Update progress theo mục tiêu đã đặt
        int currentMinutes = (int) (elapsed / 60000);
        if (targetMinutes > 0) {
            progressDuration.setProgress(Math.min(currentMinutes, targetMinutes));
        } else {
            progressDuration.setProgress(0);
        }

        // Update map periodically
        if (googleMap != null && isTracking && !isPaused) {
            updateMap();
        }
    }

    private void updateDuration(long elapsedMs) {
        long seconds = elapsedMs / 1000;
        long minutes = seconds / 60;
        long hours = minutes / 60;
        seconds %= 60;
        minutes %= 60;

        tvDuration.setText(String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds));
    }

    private void updateDistance(float km) {
        float display = UnitUtils.convertDistance(requireContext(), km);
        String unit = UnitUtils.getUnitLabel(requireContext());
        tvDistance.setText(String.format(Locale.US, "%.2f %s", display, unit));
    }

    private void updateUI() {
        if (isTracking && !isPaused) {
            btnStart.setVisibility(View.GONE);
            btnPause.setVisibility(View.VISIBLE);
            btnStop.setVisibility(View.VISIBLE);
        } else if (isPaused) {
            btnStart.setVisibility(View.GONE);
            btnPause.setVisibility(View.VISIBLE);
            btnStop.setVisibility(View.VISIBLE);
        } else {
            btnStart.setVisibility(View.VISIBLE);
            btnPause.setVisibility(View.GONE);
            btnStop.setVisibility(View.GONE);
        }
    }

    private void loadInitialData() {
        isTracking = pref.getBoolean("is_tracking", false);
        startTime = pref.getLong("start_time", 0);
        targetMinutes = pref.getInt("target_minutes", 0);
        
        updateGoalText();
        progressDuration.setMax(targetMinutes > 0 ? targetMinutes : 75);

        if (isTracking && startTime > 0) {
            isPaused = false;
            updateUI();
            startTimer();
        } else {
            updateUI();
            // Khi không tracking, hiển thị 0
            updateDistance(0f);
            tvSteps.setText("0");
            tvCalories.setText("0 kcal");
            tvPace.setText("--:--");
            tvDuration.setText("0:00:00");
        }
    }

    private void saveWorkoutToDatabase(float distanceKm) {
        // Lưu quãng đường vào DB theo ngày (cộng dồn)
        new Thread(() -> {
            try {
                String today = new java.text.SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                        .format(new java.util.Date());
                
                com.example.fittrack.database.AppDatabase db = 
                        com.example.fittrack.database.AppDatabase.getInstance(requireContext());
                com.example.fittrack.database.DailyDistanceDao dao = db.dailyDistanceDao();
                
                com.example.fittrack.database.DailyDistance record = dao.getByDate(today);
                if (record == null) {
                    // Nếu chưa có record cho ngày hôm nay, tạo mới
                    dao.insert(new com.example.fittrack.database.DailyDistance(today, distanceKm));
                } else {
                    // Nếu đã có, cộng dồn vào
                    record.distanceKm += distanceKm;
                    dao.update(record);
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    @Override
    public void onResume() {
        super.onResume();
        mapView.onResume();

        if (isTracking && !isPaused) {
            startTimer();
        }

        // Update map if tracking
        if (googleMap != null && isTracking) {
            updateMap();
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        mapView.onPause();
        stopTimer();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        mapView.onDestroy();
        stopTimer();
    }

    @Override
    public void onLowMemory() {
        super.onLowMemory();
        mapView.onLowMemory();
    }

    @Override
    public void onMapReady(@NonNull GoogleMap map) {
        googleMap = map;
        googleMap.getUiSettings().setZoomControlsEnabled(true);
        googleMap.getUiSettings().setMyLocationButtonEnabled(true);

        if (isTracking) {
            updateMap();
        }
    }

    private void updateMap() {
        try {
            googleMap.clear();
            
            // Lấy tất cả các session paths đã lưu
            String allPathsJson = pref.getString("all_session_paths", "[]");
            List<List<LatLng>> allPaths = parseAllPaths(allPathsJson);
            
            // Lấy path hiện tại đang tracking
            String currentPathJson = pref.getString("path_points", "[]");
            List<LatLng> currentPath = parsePoints(currentPathJson);
            
            // Vẽ tất cả các đường đã chạy (màu xám nhạt)
            for (List<LatLng> path : allPaths) {
                if (path.size() > 1) {
                    googleMap.addPolyline(new PolylineOptions()
                            .addAll(path)
                            .color(0xFFCCCCCC)
                            .width(8f));
                }
            }
            
            // Vẽ đường hiện tại đang tracking (màu tím đậm)
            if (currentPath.size() > 1) {
                PolylineOptions opt = new PolylineOptions()
                        .addAll(currentPath)
                        .color(0xFF673AB7)
                        .width(12f);
                googleMap.addPolyline(opt);
                
                // Add start marker cho session hiện tại
                googleMap.addMarker(new MarkerOptions()
                        .position(currentPath.get(0))
                        .title("Bắt đầu")
                        .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_GREEN)));
                
                // Move camera to last point
                googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(
                        currentPath.get(currentPath.size() - 1),
                        15f
                ));
            } else if (!allPaths.isEmpty() && !allPaths.get(allPaths.size() - 1).isEmpty()) {
                // Nếu không có đường hiện tại, zoom vào đường cuối cùng
                List<LatLng> lastPath = allPaths.get(allPaths.size() - 1);
                googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(
                        lastPath.get(lastPath.size() - 1),
                        15f
                ));
            }
        } catch (Exception ignored) {}
    }
    
    private List<List<LatLng>> parseAllPaths(String json) {
        List<List<LatLng>> allPaths = new ArrayList<>();
        try {
            // Format: [[[lat1,lng1],[lat2,lng2]],[[lat3,lng3],[lat4,lng4]]]
            String trimmed = json.replace("[[[", "").replace("]]]", "");
            if (trimmed.trim().isEmpty()) return allPaths;
            
            String[] sessions = json.split("\\]\\],\\[\\[");
            for (String session : sessions) {
                List<LatLng> path = parsePoints("[" + session + "]");
                if (!path.isEmpty()) {
                    allPaths.add(path);
                }
            }
        } catch (Exception ignored) {}
        return allPaths;
    }

    private List<LatLng> parsePoints(String json) {
        List<LatLng> pts = new ArrayList<>();
        String trimmed = json.replace("[[", "").replace("]]", "");
        if (trimmed.trim().isEmpty()) return pts;
        String[] pairs = trimmed.split("\\],\\[");
        for (String p : pairs) {
            String[] xy = p.split(",");
            if (xy.length == 2) {
                try {
                    pts.add(new LatLng(
                            Double.parseDouble(xy[0]),
                            Double.parseDouble(xy[1])
                    ));
                } catch (Exception ignored) {}
            }
        }
        return pts;
    }
}
