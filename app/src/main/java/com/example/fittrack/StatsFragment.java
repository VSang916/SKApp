package com.example.fittrack;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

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
    private TextView tvTotal7Days;
    private TextView tvTotalAllTime;
    private TextView tvAvgDaily;
    private TextView tvMaxDaily;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_stats, container, false);
        barChart = view.findViewById(R.id.weeklyBarChart);
        tvTotal7Days = view.findViewById(R.id.tv_total_7days);
        tvTotalAllTime = view.findViewById(R.id.tv_total_all_time);
        tvAvgDaily = view.findViewById(R.id.tv_avg_daily);
        tvMaxDaily = view.findViewById(R.id.tv_max_daily);

        loadWeeklyData();
        return view;
    }

    private void loadWeeklyData() {

        new Thread(() -> {
            DailyDistanceDao dao =
                    AppDatabase.getInstance(requireContext()).dailyDistanceDao();

            List<DailyDistance> list = dao.getLast7Days();
            if (shouldSeed(list)) {
                // Seed dữ liệu demo để dễ kiểm thử UI
                list = seedDemoData(dao);
            }

            float[] distances = new float[7];
            String[] labels = new String[7];

            Calendar cal = Calendar.getInstance();
            cal.add(Calendar.DAY_OF_MONTH, -6);

            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            SimpleDateFormat df = new SimpleDateFormat("EEE", Locale.getDefault());

            float totalDistance7Days = 0f; // Tổng quãng đường 7 ngày
            float maxDaily = 0f; // Quãng đường lớn nhất trong 7 ngày
            
            for (int i = 0; i < 7; i++) {
                String date = sdf.format(cal.getTime());
                labels[i] = df.format(cal.getTime());

                for (DailyDistance d : list) {
                    if (d.date.equals(date)) {
                        distances[i] = d.distanceKm;
                        totalDistance7Days += d.distanceKm;
                        if (d.distanceKm > maxDaily) {
                            maxDaily = d.distanceKm;
                        }
                        break;
                    }
                }
                cal.add(Calendar.DAY_OF_MONTH, 1);
            }

            // Lấy tổng quãng đường từ khi sử dụng
            Float totalAllTime = dao.getTotalDistance();
            if (totalAllTime == null) totalAllTime = 0f;

            // Tính trung bình mỗi ngày (7 ngày)
            float avgDaily = totalDistance7Days / 7f;

            final float total7DaysFinal = totalDistance7Days;
            final float totalAllTimeFinal = totalAllTime;
            final float avgDailyFinal = avgDaily;
            final float maxDailyFinal = maxDaily;

            requireActivity().runOnUiThread(() -> {
                drawBarChart(distances, labels);
                updateStatistics(total7DaysFinal, totalAllTimeFinal, avgDailyFinal, maxDailyFinal);
            });
        }).start();
    }

    private boolean shouldSeed(List<DailyDistance> list) {
        if (list == null || list.isEmpty()) return true;
        float total = 0f;
        for (DailyDistance d : list) {
            total += d.distanceKm;
        }
        return total == 0f;
    }

    // Thêm 7 ngày dữ liệu mẫu (cũ → mới) để xem chart khi DB trống
    private List<DailyDistance> seedDemoData(DailyDistanceDao dao) {
        List<DailyDistance> seeded = new ArrayList<>();

        // Giá trị lớn hơn để biểu đồ nhìn rõ
        float[] demo = new float[]{2.0f, 4.5f, 3.8f, 6.0f, 5.2f, 7.6f, 9.3f};
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_MONTH, -6);

        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        for (float km : demo) {
            String d = sdf.format(cal.getTime());
            DailyDistance item = new DailyDistance(d, km);
            dao.insert(item);
            seeded.add(item);
            cal.add(Calendar.DAY_OF_MONTH, 1);
        }
        return seeded;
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

        BarData data = new BarData(set);
        data.setBarWidth(0.5f); // rộng hơn để dễ nhìn
        barChart.setData(data);
        barChart.getXAxis().setValueFormatter(new IndexAxisValueFormatter(labels));
        barChart.getAxisLeft().setAxisMinimum(0f);
        barChart.getAxisRight().setAxisMinimum(0f);
        barChart.getDescription().setEnabled(false);
        barChart.invalidate();
    }

    private void updateStatistics(float total7Days, float totalAllTime, float avgDaily, float maxDaily) {
        String unit = UnitUtils.getUnitLabel(requireContext());
        
        float displayTotal7Days = UnitUtils.convertDistance(requireContext(), total7Days);
        tvTotal7Days.setText(String.format(Locale.US, 
                "Tổng quãng đường 7 ngày: %.2f %s", displayTotal7Days, unit));

        float displayTotalAllTime = UnitUtils.convertDistance(requireContext(), totalAllTime);
        tvTotalAllTime.setText(String.format(Locale.US, 
                "Tổng quãng đường từ khi sử dụng: %.2f %s", displayTotalAllTime, unit));

        float displayAvgDaily = UnitUtils.convertDistance(requireContext(), avgDaily);
        tvAvgDaily.setText(String.format(Locale.US, 
                "Trung bình mỗi ngày (7 ngày): %.2f %s", displayAvgDaily, unit));

        float displayMaxDaily = UnitUtils.convertDistance(requireContext(), maxDaily);
        tvMaxDaily.setText(String.format(Locale.US, 
                "Ngày đi nhiều nhất (7 ngày): %.2f %s", displayMaxDaily, unit));
    }
}
