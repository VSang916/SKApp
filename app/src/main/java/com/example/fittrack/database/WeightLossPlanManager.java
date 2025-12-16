package com.example.fittrack.database;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class WeightLossPlanManager {

    private final SharedPreferences prefs;
    private final Context context;

    public WeightLossPlanManager(Context context) {
        this.context = context.getApplicationContext();
        prefs = context.getSharedPreferences(
                "weight_loss_plan_pref",
                Context.MODE_PRIVATE
        );
    }

    // ===== USER INFO =====
    public void saveUserInfo(float currentWeight, float height, float targetWeight, int days) {
        prefs.edit()
                .putFloat("current_weight", currentWeight)
                .putFloat("height", height)
                .putFloat("target_weight", targetWeight)
                .putInt("target_days", days)
                .apply();
    }

    public float getCurrentWeight() {
        return prefs.getFloat("current_weight", 0f);
    }

    public float getHeight() {
        return prefs.getFloat("height", 0f);
    }

    public float getTargetWeight() {
        return prefs.getFloat("target_weight", 0f);
    }

    public int getTargetDays() {
        return prefs.getInt("target_days", 0);
    }

    // ===== PLAN =====
    public void savePlan(JSONArray dailyPlan) {
        prefs.edit()
                .putString("daily_plan", dailyPlan.toString())
                .putString("plan_start_date", today())
                .apply();
    }

    public JSONArray getPlan() {
        try {
            return new JSONArray(prefs.getString("daily_plan", "[]"));
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    public JSONObject getTodayPlan() {
        try {
            JSONArray plan = getPlan();
            String today = today();
            for (int i = 0; i < plan.length(); i++) {
                JSONObject day = plan.getJSONObject(i);
                if (day.getString("date").equals(today)) {
                    return day;
                }
            }
        } catch (Exception ignored) {}
        return null;
    }

    public void updateDayPlan(String date, JSONObject dayPlan) {
        try {
            JSONArray plan = getPlan();
            for (int i = 0; i < plan.length(); i++) {
                JSONObject day = plan.getJSONObject(i);
                if (day.getString("date").equals(date)) {
                    plan.put(i, dayPlan);
                    prefs.edit().putString("daily_plan", plan.toString()).apply();
                    return;
                }
            }
            // Nếu chưa có, thêm mới
            plan.put(dayPlan);
            prefs.edit().putString("daily_plan", plan.toString()).apply();
        } catch (Exception ignored) {}
    }

    public boolean hasPlan() {
        return !prefs.getString("daily_plan", "[]").equals("[]");
    }

    private String today() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                .format(new Date());
    }
}

