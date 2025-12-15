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

import com.google.android.gms.maps.*;

import java.util.Locale;

public class HomeFragment extends Fragment implements OnMapReadyCallback {

    private TextView tvDistance, tvLocation;
    private MapView mapView;

    private SharedPreferences pref;

    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            ViewGroup container,
            Bundle savedInstanceState
    ) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);

        tvDistance = view.findViewById(R.id.tv_distance);
        tvLocation = view.findViewById(R.id.tv_location);

        pref = requireContext()
                .getSharedPreferences("home_data", Context.MODE_PRIVATE);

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
    }

    @Override public void onMapReady(@NonNull GoogleMap googleMap) {}
    @Override public void onPause() { super.onPause(); mapView.onPause(); }
    @Override public void onDestroy() { super.onDestroy(); mapView.onDestroy(); }
    @Override public void onLowMemory() { super.onLowMemory(); mapView.onLowMemory(); }
}
