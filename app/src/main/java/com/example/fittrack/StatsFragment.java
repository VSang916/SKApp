package com.example.fittrack;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.fragment.app.Fragment;

import com.example.fittrack.database.AppDatabase;
import com.example.fittrack.database.DailyDistance;
import com.example.fittrack.database.DailyDistanceDao;
import com.example.fittrack.UnitUtils;
import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.data.*;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;

import java.text.SimpleDateFormat;
import java.util.*;

public class StatsFragment extends Fragment {

    private BarChart barChart;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_stats, container, false);
        barChart = view.findViewById(R.id.weeklyBarChart);

        loadWeeklyData();
        return view;
    }

    private void loadWeeklyData() {

        new Thread(() -> {
            DailyDistanceDao dao =
                    AppDatabase.getInstance(requireContext()).dailyDistanceDao();

            List<DailyDistance> list = dao.getLast7Days();

            float[] distances = new float[7];
            String[] labels = new String[7];

            Calendar cal = Calendar.getInstance();
            cal.add(Calendar.DAY_OF_MONTH, -6);

            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            SimpleDateFormat df = new SimpleDateFormat("EEE", Locale.getDefault());

            for (int i = 0; i < 7; i++) {
                String date = sdf.format(cal.getTime());
                labels[i] = df.format(cal.getTime());

                for (DailyDistance d : list) {
                    if (d.date.equals(date)) {
                        distances[i] = d.distanceKm;
                        break;
                    }
                }
                cal.add(Calendar.DAY_OF_MONTH, 1);
            }

            requireActivity().runOnUiThread(() ->
                    drawBarChart(distances, labels));
        }).start();
    }

    private void drawBarChart(float[] distances, String[] labels) {

        ArrayList<BarEntry> entries = new ArrayList<>();
        for (int i = 0; i < distances.length; i++) {
            entries.add(new BarEntry(
                    i,
                    UnitUtils.convertDistance(requireContext(), distances[i])
            ));
        }

        BarDataSet set = new BarDataSet(
                entries,
                "Quãng đường (" + UnitUtils.getUnitLabel(requireContext()) + ")"
        );

        barChart.setData(new BarData(set));
        barChart.getXAxis().setValueFormatter(new IndexAxisValueFormatter(labels));
        barChart.getAxisLeft().setAxisMinimum(0f);
        barChart.getAxisRight().setAxisMinimum(0f);
        barChart.getDescription().setEnabled(false);
        barChart.invalidate();
    }
}
