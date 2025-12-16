package com.example.fittrack;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.fittrack.database.AppDatabase;
import com.example.fittrack.database.DailyDistance;
import com.example.fittrack.database.DailyDistanceDao;
import com.google.android.gms.maps.*;
import com.google.android.gms.maps.model.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class HomeFragment extends Fragment implements OnMapReadyCallback {

    private TextView tvDistance, tvLocation, tvSteps;
    private MapView mapView;
    private RecyclerView rvHistory;
    private HistoryAdapter historyAdapter;

    private SharedPreferences pref;
    private DailyDistanceDao dao;

    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            ViewGroup container,
            Bundle savedInstanceState
    ) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);

        tvDistance = view.findViewById(R.id.tv_distance);
        tvLocation = view.findViewById(R.id.tv_location);
        tvSteps = view.findViewById(R.id.tv_steps);
        rvHistory = view.findViewById(R.id.rv_workout_history);

        rvHistory.setLayoutManager(new LinearLayoutManager(requireContext()));
        historyAdapter = new HistoryAdapter();
        rvHistory.setAdapter(historyAdapter);

        pref = requireContext()
                .getSharedPreferences("home_data", Context.MODE_PRIVATE);
        dao = AppDatabase.getInstance(requireContext()).dailyDistanceDao();

        mapView = view.findViewById(R.id.mapView);
        mapView.onCreate(savedInstanceState);
        mapView.getMapAsync(this);

        tvLocation.setText("GPS đang chạy nền…");

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        mapView.onResume();

        float meters = pref.getFloat("total_distance", 0f);
        float km = meters / 1000f;

        float display = UnitUtils.convertDistance(requireContext(), km);
        String unit = UnitUtils.getUnitLabel(requireContext());

        tvDistance.setText(
                String.format(Locale.US, "%.3f %s", display, unit)
        );

        int steps = pref.getInt("total_steps", 0);
        tvSteps.setText(String.valueOf(steps));

        String lat = pref.getString("last_lat", "");
        String lng = pref.getString("last_lng", "");
        if (!lat.isEmpty() && !lng.isEmpty()) {
            tvLocation.setText(
                    String.format(Locale.US, "Lat: %s, Lng: %s", lat, lng)
            );
        }

        loadHistory();
    }

    @Override public void onMapReady(@NonNull GoogleMap googleMap) {
        try {
            String json = pref.getString("path_points", "[]");
            List<LatLng> pts = parsePoints(json);
            if (pts.size() > 1) {
                PolylineOptions opt = new PolylineOptions()
                        .addAll(pts)
                        .color(0xFF673AB7)
                        .width(8f);
                googleMap.addPolyline(opt);
                googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(
                        pts.get(pts.size() - 1),
                        15f
                ));
            }
        } catch (Exception ignored) {}
    }
    @Override public void onPause() { super.onPause(); mapView.onPause(); }
    @Override public void onDestroy() { super.onDestroy(); mapView.onDestroy(); }
    @Override public void onLowMemory() { super.onLowMemory(); mapView.onLowMemory(); }

    // ===== LOAD HISTORY =====
    private void loadHistory() {
        new Thread(() -> {
            List<DailyDistance> list = dao.getLast7Days();
            requireActivity().runOnUiThread(() -> historyAdapter.setData(list));
        }).start();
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

    // ===== ADAPTER =====
    private static class HistoryAdapter extends RecyclerView.Adapter<HistoryViewHolder> {
        private List<DailyDistance> data = new ArrayList<>();

        void setData(List<DailyDistance> list) {
            data = list != null ? list : new ArrayList<>();
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public HistoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_daily_stat, parent, false);
            return new HistoryViewHolder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull HistoryViewHolder holder, int position) {
            DailyDistance d = data.get(position);
            holder.bind(d);
        }

        @Override
        public int getItemCount() {
            return data.size();
        }
    }

    private static class HistoryViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvDate;
        private final TextView tvDistance;

        HistoryViewHolder(@NonNull View itemView) {
            super(itemView);
            tvDate = itemView.findViewById(R.id.tv_date);
            tvDistance = itemView.findViewById(R.id.tv_distance);
        }

        void bind(DailyDistance d) {
            tvDate.setText(d.date);
            tvDistance.setText(String.format(Locale.US, "%.3f km", d.distanceKm));
        }
    }
}
