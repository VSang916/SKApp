package com.example.fittrack;

import android.app.Dialog;
import android.os.Bundle;
import androidx.fragment.app.Fragment;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.example.fittrack.database.AppDatabase;
import com.example.fittrack.database.DailyDistance;
import com.example.fittrack.database.DailyDistanceDao;
import com.example.fittrack.database.DailyGoalManager;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class WorkoutFragment extends Fragment {

    private DailyDistanceDao distanceDao;
    private LinearLayout parent;

    public WorkoutFragment() {}

    @Override
    public View onCreateView(
            LayoutInflater inflater,
            ViewGroup container,
            Bundle savedInstanceState
    ) {

        View view = inflater.inflate(R.layout.fragment_workout, container, false);
        parent = view.findViewById(R.id.workout_parent_layout);

        distanceDao = AppDatabase
                .getInstance(requireContext())
                .dailyDistanceDao();

        loadDataAsync(inflater);
        return view;
    }

    private void loadDataAsync(LayoutInflater inflater) {
        new Thread(() -> {
            if (!isAdded()) return;

            DailyGoalManager goalManager =
                    new DailyGoalManager(requireContext());

            String today = new SimpleDateFormat(
                    "yyyy-MM-dd",
                    Locale.getDefault()
            ).format(new Date());

            DailyDistance record = distanceDao.getByDate(today);
            float todayDistanceKm =
                    (record != null) ? record.distanceKm : 0f;

            if (record == null) {
                // Seed dữ liệu demo cho hôm nay để UI có nội dung
                record = new DailyDistance(today, 3.5f);
                distanceDao.insert(record);
                todayDistanceKm = record.distanceKm;
            }

            goalManager.updateTodayDistance(todayDistanceKm);

            float goalKm = goalManager.getTodayGoal();
            JSONArray historyArr = goalManager.getHistory();
            if (historyArr.length() == 0) {
                historyArr = createDemoHistory();
            }

            final float todayDistanceKmFinal = todayDistanceKm;
            final float goalKmFinal = goalKm;
            final JSONArray historyArrFinal = historyArr;

            new Handler(Looper.getMainLooper()).post(() -> {
                if (!isAdded()) return;

                addTodayCard(
                        inflater,
                        todayDistanceKmFinal,
                        goalKmFinal,
                        goalManager
                );

                addHistory(inflater, historyArrFinal);
            });
        }).start();
    }

    // ================= TODAY CARD =================

    private void addTodayCard(
            LayoutInflater inflater,
            float todayDistanceKm,
            float goalKm,
            DailyGoalManager goalManager
    ) {
        if (!isAdded()) return;

        View todayCard =
                inflater.inflate(R.layout.item_goal_status, parent, false);

        TextView txtToday =
                todayCard.findViewById(R.id.todayDistance);

        TextView txtStatus =
                todayCard.findViewById(R.id.goalStatus);

        Button btnSet =
                todayCard.findViewById(R.id.btnSetGoal);

        // ⭐ DÙNG UNITUTILS – CHUẨN
        float displayToday =
                UnitUtils.convertDistance(requireContext(), todayDistanceKm);

        float displayGoal =
                UnitUtils.convertDistance(requireContext(), goalKm);

        String unitLabel =
                UnitUtils.getUnitLabel(requireContext());

        txtToday.setText(
                String.format(
                        Locale.US,
                        "Hôm nay: %.3f / %.3f %s",
                        displayToday,
                        displayGoal,
                        unitLabel
                )
        );

        boolean done = todayDistanceKm >= goalKm;

        txtStatus.setText(
                done ? "Trạng thái: Đạt" : "Trạng thái: Chưa đạt"
        );

        txtStatus.setTextColor(
                done ? 0xFF00A000 : 0xFFD00000
        );

        btnSet.setOnClickListener(
                v -> showGoalDialog(goalManager)
        );

        parent.addView(todayCard);
    }

    // ================= HISTORY =================

    private void addHistory(
            LayoutInflater inflater,
            JSONArray arr
    ) {
        if (!isAdded()) return;

        TextView title = new TextView(requireContext());
        title.setText("Lịch sử mục tiêu:");
        title.setTextSize(20);
        title.setPadding(20, 20, 20, 10);
        parent.addView(title);

        for (int i = 0; i < arr.length(); i++) {
            try {
                JSONObject o = arr.getJSONObject(i);

                String date = o.getString("date");
                float goalKm = (float) o.getDouble("goal");
                float distanceKm = (float) o.getDouble("distance");
                String status = o.getString("status");

                View card =
                        inflater.inflate(
                                R.layout.item_history,
                                parent,
                                false
                        );

                TextView txtDate =
                        card.findViewById(R.id.historyDate);

                TextView txtDistance =
                        card.findViewById(R.id.historyDistance);

                TextView txtGoal =
                        card.findViewById(R.id.historyGoal);

                txtDate.setText(date + " — " + status);
                txtDate.setTextColor(
                        status.equals("Đạt")
                                ? 0xFF00A000
                                : 0xFFD00000
                );

                // ⭐ DÙNG UNITUTILS
                float displayDistance =
                        UnitUtils.convertDistance(
                                requireContext(),
                                distanceKm
                        );

                float displayGoal =
                        UnitUtils.convertDistance(
                                requireContext(),
                                goalKm
                        );

                String unitLabel =
                        UnitUtils.getUnitLabel(requireContext());

                txtDistance.setText(
                        String.format(
                                Locale.US,
                                "Đi được: %.3f %s",
                                displayDistance,
                                unitLabel
                        )
                );

                txtGoal.setText(
                        String.format(
                                Locale.US,
                                "Mục tiêu: %.3f %s",
                                displayGoal,
                                unitLabel
                        )
                );

                parent.addView(card);

            } catch (Exception ignored) {}
        }
    }

    // Tạo lịch sử giả lập để xem nhanh khi chưa có dữ liệu thật
    private JSONArray createDemoHistory() {
        JSONArray arr = new JSONArray();
        try {
            String[] dates = {"2025-01-01", "2025-01-02", "2025-01-03"};
            float[] goals = {5f, 6f, 4f};
            float[] distances = {5.2f, 3.1f, 4.0f};
            String[] status = {"Đạt", "Chưa đạt", "Đạt"};

            for (int i = 0; i < dates.length; i++) {
                JSONObject o = new JSONObject();
                o.put("date", dates[i]);
                o.put("goal", goals[i]);
                o.put("distance", distances[i]);
                o.put("status", status[i]);
                o.put("notified", false);
                arr.put(o);
            }
        } catch (Exception ignored) {}
        return arr;
    }

    // ================= SET GOAL =================

    private void showGoalDialog(DailyGoalManager manager) {
        if (!isAdded()) return;

        Dialog dialog = new Dialog(requireContext());
        dialog.setContentView(R.layout.fragment_daily_goal);

        EditText input = dialog.findViewById(R.id.goalInput);
        Button save = dialog.findViewById(R.id.saveGoalBtn);

        input.setHint("Nhập mục tiêu (" +
                UnitUtils.getUnitLabel(requireContext()) + ")");

        save.setOnClickListener(v -> {
            try {
                float userInput =
                        Float.parseFloat(input.getText().toString());

                // ⭐ CHUYỂN INPUT → KM TRƯỚC KHI LƯU
                float goalKm =
                        UnitUtils.inputToKm(requireContext(), userInput);

                manager.setTodayGoal(goalKm);
                dialog.dismiss();

                if (isAdded()) requireActivity().recreate();

            } catch (Exception e) {
                input.setError("Giá trị không hợp lệ");
            }
        });

        dialog.show();
    }
}
