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

            // Kiểm tra nếu có plan giảm cân, lấy goal từ plan
            com.example.fittrack.database.WeightLossPlanManager planManager = 
                    new com.example.fittrack.database.WeightLossPlanManager(requireContext());
            float goalKm = goalManager.getTodayGoal();
            
            if (goalKm == 0f && planManager.hasPlan()) {
                // Nếu chưa có goal hôm nay nhưng có plan, lấy từ plan
                try {
                    org.json.JSONObject todayPlan = planManager.getTodayPlan();
                    if (todayPlan != null) {
                        goalKm = (float) todayPlan.optDouble("target_distance_km", 0);
                        if (goalKm > 0) {
                            goalManager.setTodayGoal(goalKm);
                        }
                    }
                } catch (Exception ignored) {}
            }
            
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

        // Kiểm tra nếu đã có plan thì đổi text button
        com.example.fittrack.database.WeightLossPlanManager planManager = 
                new com.example.fittrack.database.WeightLossPlanManager(requireContext());
        if (planManager.hasPlan()) {
            btnSet.setText("Sửa lộ trình");
        }
        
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

        com.example.fittrack.database.WeightLossPlanManager planManager = 
                new com.example.fittrack.database.WeightLossPlanManager(requireContext());
        
        // Nếu đã có plan, cho phép sửa plan hiện tại
        if (planManager.hasPlan()) {
            showEditPlanDialog(planManager);
            return;
        }

        // Nếu chưa có plan, tạo mới
        Dialog inputDialog = new Dialog(requireContext());
        inputDialog.setContentView(R.layout.dialog_weight_loss_input);

        android.widget.EditText etCurrentWeight = inputDialog.findViewById(R.id.et_current_weight);
        android.widget.EditText etHeight = inputDialog.findViewById(R.id.et_height);
        android.widget.EditText etTargetWeight = inputDialog.findViewById(R.id.et_target_weight);
        android.widget.EditText etDays = inputDialog.findViewById(R.id.et_days);
        android.widget.Button btnGenerate = inputDialog.findViewById(R.id.btn_generate_plan);

        // Load existing data if available
        if (planManager.getCurrentWeight() > 0) {
            etCurrentWeight.setText(String.valueOf(planManager.getCurrentWeight()));
            etHeight.setText(String.valueOf(planManager.getHeight()));
            etTargetWeight.setText(String.valueOf(planManager.getTargetWeight()));
            etDays.setText(String.valueOf(planManager.getTargetDays()));
        }

        btnGenerate.setOnClickListener(v -> {
            try {
                float currentWeight = Float.parseFloat(etCurrentWeight.getText().toString());
                float height = Float.parseFloat(etHeight.getText().toString());
                float targetWeight = Float.parseFloat(etTargetWeight.getText().toString());
                int days = Integer.parseInt(etDays.getText().toString());

                if (currentWeight <= 0 || height <= 0 || targetWeight <= 0 || days <= 0) {
                    android.widget.Toast.makeText(requireContext(), "Vui lòng nhập giá trị hợp lệ", android.widget.Toast.LENGTH_SHORT).show();
                    return;
                }

                if (targetWeight >= currentWeight) {
                    android.widget.Toast.makeText(requireContext(), "Cân nặng mục tiêu phải nhỏ hơn cân nặng hiện tại", android.widget.Toast.LENGTH_SHORT).show();
                    return;
                }

                inputDialog.dismiss();
                generatePlan(currentWeight, height, targetWeight, days, planManager);

            } catch (Exception e) {
                android.widget.Toast.makeText(requireContext(), "Vui lòng nhập đầy đủ thông tin", android.widget.Toast.LENGTH_SHORT).show();
            }
        });

        inputDialog.show();
    }

    private void generatePlan(float currentWeight, float height, float targetWeight, int days,
                              com.example.fittrack.database.WeightLossPlanManager planManager) {
        android.app.ProgressDialog progress = new android.app.ProgressDialog(requireContext());
        progress.setMessage("Đang tạo lộ trình...");
        progress.setCancelable(false);
        progress.show();

        com.example.fittrack.service.WeightLossPlanService service = 
                new com.example.fittrack.service.WeightLossPlanService(requireContext());
        
        service.generatePlan(currentWeight, height, targetWeight, days, 
                new com.example.fittrack.service.WeightLossPlanService.PlanCallback() {
            @Override
            public void onSuccess(org.json.JSONArray plan) {
                progress.dismiss();
                if (isAdded()) {
                    showPlanReviewDialog(plan, currentWeight, height, targetWeight, days, planManager);
                }
            }

            @Override
            public void onError(String error) {
                progress.dismiss();
                if (isAdded()) {
                    android.widget.Toast.makeText(requireContext(), "Lỗi: " + error, android.widget.Toast.LENGTH_LONG).show();
                }
            }
        });
    }

    private void showPlanReviewDialog(org.json.JSONArray plan, float currentWeight, float height,
                                     float targetWeight, int days,
                                     com.example.fittrack.database.WeightLossPlanManager planManager) {
        Dialog reviewDialog = new Dialog(requireContext());
        reviewDialog.setContentView(R.layout.dialog_plan_review);
        reviewDialog.getWindow().setLayout(android.view.ViewGroup.LayoutParams.MATCH_PARENT, 
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT);

        android.widget.TextView tvSummary = reviewDialog.findViewById(R.id.tv_plan_summary);
        android.widget.LinearLayout planList = reviewDialog.findViewById(R.id.plan_list);
        android.widget.Button btnEdit = reviewDialog.findViewById(R.id.btn_edit_plan);
        android.widget.Button btnConfirm = reviewDialog.findViewById(R.id.btn_confirm_plan);

        // Summary
        tvSummary.setText(String.format(Locale.US,
                "Cân nặng: %.1f kg → %.1f kg\nChiều cao: %.1f cm\nThời gian: %d ngày",
                currentWeight, targetWeight, height, days));

        // Display plan
        try {
            for (int i = 0; i < Math.min(plan.length(), 7); i++) { // Show first 7 days
                org.json.JSONObject day = plan.getJSONObject(i);
                android.widget.TextView tv = new android.widget.TextView(requireContext());
                tv.setText(String.format(Locale.US, "%s: %.0f kcal, %.1f km - %s",
                        day.getString("date"),
                        day.optDouble("target_calories", 0),
                        day.optDouble("target_distance_km", 0),
                        day.optString("notes", "")));
                tv.setPadding(8, 8, 8, 8);
                planList.addView(tv);
            }
            if (plan.length() > 7) {
                android.widget.TextView tv = new android.widget.TextView(requireContext());
                tv.setText("... và " + (plan.length() - 7) + " ngày nữa");
                tv.setPadding(8, 8, 8, 8);
                planList.addView(tv);
            }
        } catch (Exception e) {
            // Error displaying plan
        }

        btnEdit.setOnClickListener(v -> {
            reviewDialog.dismiss();
            showGoalDialog(new DailyGoalManager(requireContext()));
        });

        btnConfirm.setOnClickListener(v -> {
            // Save plan
            planManager.saveUserInfo(currentWeight, height, targetWeight, days);
            planManager.savePlan(plan);
            
            // Set today's goal from plan
            try {
                org.json.JSONObject todayPlan = planManager.getTodayPlan();
                if (todayPlan != null) {
                    float targetKm = (float) todayPlan.optDouble("target_distance_km", 0);
                    if (targetKm > 0) {
                        new DailyGoalManager(requireContext()).setTodayGoal(targetKm);
                    }
                }
            } catch (Exception e) {
                // Error
            }

            reviewDialog.dismiss();
            if (isAdded()) requireActivity().recreate();
        });

        reviewDialog.show();
    }

    private void showEditPlanDialog(com.example.fittrack.database.WeightLossPlanManager planManager) {
        Dialog editDialog = new Dialog(requireContext());
        editDialog.setContentView(R.layout.dialog_plan_review);
        editDialog.getWindow().setLayout(android.view.ViewGroup.LayoutParams.MATCH_PARENT, 
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT);

        android.widget.TextView tvSummary = editDialog.findViewById(R.id.tv_plan_summary);
        android.widget.LinearLayout planList = editDialog.findViewById(R.id.plan_list);
        android.widget.Button btnEdit = editDialog.findViewById(R.id.btn_edit_plan);
        android.widget.Button btnConfirm = editDialog.findViewById(R.id.btn_confirm_plan);

        // Summary
        tvSummary.setText(String.format(Locale.US,
                "Cân nặng: %.1f kg → %.1f kg\nChiều cao: %.1f cm\nThời gian: %d ngày\n\nLộ trình hiện tại:",
                planManager.getCurrentWeight(), planManager.getTargetWeight(), 
                planManager.getHeight(), planManager.getTargetDays()));

        // Display current plan
        try {
            org.json.JSONArray plan = planManager.getPlan();
            for (int i = 0; i < Math.min(plan.length(), 10); i++) {
                org.json.JSONObject day = plan.getJSONObject(i);
                android.widget.LinearLayout row = new android.widget.LinearLayout(requireContext());
                row.setOrientation(android.widget.LinearLayout.HORIZONTAL);
                row.setPadding(8, 8, 8, 8);

                android.widget.TextView tv = new android.widget.TextView(requireContext());
                tv.setText(String.format(Locale.US, "%s: %.0f kcal, %.1f km",
                        day.getString("date"),
                        day.optDouble("target_calories", 0),
                        day.optDouble("target_distance_km", 0)));
                tv.setLayoutParams(new android.widget.LinearLayout.LayoutParams(0, 
                        android.widget.LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

                android.widget.Button btnEditDay = new android.widget.Button(requireContext());
                btnEditDay.setText("Sửa");
                btnEditDay.setOnClickListener(v -> {
                    editDayPlan(day, planManager, editDialog);
                });

                row.addView(tv);
                row.addView(btnEditDay);
                planList.addView(row);
            }
        } catch (Exception e) {
            // Error
        }

        btnEdit.setText("Tạo lại");
        btnEdit.setOnClickListener(v -> {
            editDialog.dismiss();
            showRecreatePlanDialog(planManager);
        });

        btnConfirm.setText("Đóng");
        btnConfirm.setOnClickListener(v -> {
            editDialog.dismiss();
            if (isAdded()) requireActivity().recreate();
        });

        editDialog.show();
    }

    private void editDayPlan(org.json.JSONObject dayPlan, 
                            com.example.fittrack.database.WeightLossPlanManager planManager,
                            Dialog parentDialog) {
        Dialog editDayDialog = new Dialog(requireContext());
        editDayDialog.setContentView(R.layout.fragment_daily_goal);

        android.widget.EditText input = editDayDialog.findViewById(R.id.goalInput);
        android.widget.Button save = editDayDialog.findViewById(R.id.saveGoalBtn);

        try {
            input.setHint("Nhập quãng đường mục tiêu (km)");
            input.setText(String.valueOf(dayPlan.optDouble("target_distance_km", 0)));
        } catch (Exception e) {
            // Error
        }

        save.setOnClickListener(v -> {
            try {
                float newDistance = Float.parseFloat(input.getText().toString());
                dayPlan.put("target_distance_km", newDistance);
                planManager.updateDayPlan(dayPlan.getString("date"), dayPlan);
                
                // Update today goal if this is today
                String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                        .format(new Date());
                if (dayPlan.getString("date").equals(today)) {
                    new DailyGoalManager(requireContext()).setTodayGoal(newDistance);
                }
                
                editDayDialog.dismiss();
                parentDialog.dismiss();
                if (isAdded()) requireActivity().recreate();
            } catch (Exception e) {
                input.setError("Giá trị không hợp lệ");
            }
        });

        editDayDialog.show();
    }

    private void showRecreatePlanDialog(com.example.fittrack.database.WeightLossPlanManager planManager) {
        if (!isAdded()) return;

        Dialog recreateDialog = new Dialog(requireContext());
        recreateDialog.setContentView(R.layout.dialog_recreate_plan);
        recreateDialog.getWindow().setLayout(android.view.ViewGroup.LayoutParams.MATCH_PARENT, 
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT);

        Button btnSameGoal = recreateDialog.findViewById(R.id.btn_recreate_same_goal);
        Button btnNewGoal = recreateDialog.findViewById(R.id.btn_recreate_new_goal);
        Button btnCancel = recreateDialog.findViewById(R.id.btn_recreate_cancel);

        btnSameGoal.setOnClickListener(v -> {
            recreateDialog.dismiss();
            // Tạo lại với mục tiêu cũ
            recreatePlanWithSameGoal(planManager);
        });

        btnNewGoal.setOnClickListener(v -> {
            recreateDialog.dismiss();
            // Tạo lại với mục tiêu mới
            showGoalDialog(new DailyGoalManager(requireContext()));
        });

        btnCancel.setOnClickListener(v -> recreateDialog.dismiss());

        recreateDialog.show();
    }

    private void recreatePlanWithSameGoal(com.example.fittrack.database.WeightLossPlanManager planManager) {
        if (!isAdded()) return;

        float currentWeight = planManager.getCurrentWeight();
        float height = planManager.getHeight();
        float targetWeight = planManager.getTargetWeight();
        int days = planManager.getTargetDays();

        if (currentWeight <= 0 || height <= 0 || targetWeight <= 0 || days <= 0) {
            android.widget.Toast.makeText(requireContext(), 
                    "Thông tin mục tiêu không hợp lệ", android.widget.Toast.LENGTH_SHORT).show();
            return;
        }

        // Hiển thị loading
        android.app.ProgressDialog progress = new android.app.ProgressDialog(requireContext());
        progress.setMessage("Đang tạo lại lộ trình...");
        progress.setCancelable(false);
        progress.show();

        com.example.fittrack.service.WeightLossPlanService service = 
                new com.example.fittrack.service.WeightLossPlanService(requireContext());

        service.generatePlan(currentWeight, height, targetWeight, days, 
                new com.example.fittrack.service.WeightLossPlanService.PlanCallback() {
            @Override
            public void onSuccess(org.json.JSONArray plan) {
                progress.dismiss();
                if (isAdded()) {
                    planManager.savePlan(plan);
                    android.widget.Toast.makeText(requireContext(), 
                            "Đã tạo lại lộ trình thành công", android.widget.Toast.LENGTH_SHORT).show();
                    requireActivity().recreate();
                }
            }

            @Override
            public void onError(String error) {
                progress.dismiss();
                if (isAdded()) {
                    android.widget.Toast.makeText(requireContext(), 
                            "Lỗi: " + error, android.widget.Toast.LENGTH_LONG).show();
                }
            }
        });
    }
}
