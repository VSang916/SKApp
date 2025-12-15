package com.example.fittrack.database;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.fittrack.NotificationUtils;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class DailyGoalManager {

    private final SharedPreferences prefs;
    private final Context context;

    public DailyGoalManager(Context context) {
        this.context = context.getApplicationContext();
        prefs = context.getSharedPreferences(
                "daily_goal_pref",
                Context.MODE_PRIVATE
        );
    }

    private String today() {
        return new SimpleDateFormat(
                "yyyy-MM-dd",
                Locale.getDefault()
        ).format(new Date());
    }

    // ===== SET GOAL =====
    public void setTodayGoal(float km) {
        km = round(km);

        prefs.edit()
                .putFloat("today_goal", km)
                .putString("today_date", today())
                .apply();

        saveHistory(km);
    }

    public float getTodayGoal() {
        String d = prefs.getString("today_date", "");
        if (!d.equals(today())) return 0f;
        return prefs.getFloat("today_goal", 0f);
    }

    // ===== SAVE HISTORY =====
    private void saveHistory(float goalKm) {
        try {
            JSONArray arr =
                    new JSONArray(prefs.getString("goal_history", "[]"));

            String t = today();

            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                if (o.getString("date").equals(t)) {
                    o.put("goal", round(goalKm));
                    prefs.edit()
                            .putString("goal_history", arr.toString())
                            .apply();
                    return;
                }
            }

            JSONObject obj = new JSONObject();
            obj.put("date", t);
            obj.put("goal", round(goalKm));
            obj.put("distance", 0f);
            obj.put("status", "Chưa đạt");
            obj.put("notified", false);

            arr.put(obj);
            prefs.edit()
                    .putString("goal_history", arr.toString())
                    .apply();

        } catch (Exception ignored) {}
    }

    // ===== UPDATE DISTANCE & NOTIFY =====
    public void updateTodayDistance(float distanceKm) {
        distanceKm = round(distanceKm);

        try {
            JSONArray arr =
                    new JSONArray(prefs.getString("goal_history", "[]"));

            String t = today();
            float goal = getTodayGoal();

            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);

                if (o.getString("date").equals(t)) {

                    o.put("distance", distanceKm);
                    o.put(
                            "status",
                            distanceKm >= goal ? "Đạt" : "Chưa đạt"
                    );

                    boolean notified =
                            o.optBoolean("notified", false);

                    if (distanceKm >= goal && !notified && goal > 0) {
                        o.put("notified", true);

                        prefs.edit()
                                .putString(
                                        "goal_history",
                                        arr.toString()
                                )
                                .apply();

                        onGoalReached(goal);
                    } else {
                        prefs.edit()
                                .putString(
                                        "goal_history",
                                        arr.toString()
                                )
                                .apply();
                    }
                    return;
                }
            }

        } catch (Exception ignored) {}
    }

    public JSONArray getHistory() {
        try {
            return new JSONArray(
                    prefs.getString("goal_history", "[]")
            );
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    private float round(float x) {
        return (float) Math.round(x * 1000) / 1000f;
    }

    // 🔔 NOTIFICATION + RUNG
    private void onGoalReached(float goalKm) {

        SharedPreferences settingsPrefs =
                context.getSharedPreferences(
                        "settings_pref",
                        Context.MODE_PRIVATE
                );

        String unit = settingsPrefs.getString("unit", "km");

        float displayGoal =
                unit.equals("m")
                        ? goalKm * 1000f
                        : goalKm;

        String unitLabel =
                unit.equals("m") ? "m" : "km";

        String message =
                "Bạn đã đạt mục tiêu hôm nay: " +
                        String.format(
                                Locale.US,
                                "%.3f %s",
                                displayGoal,
                                unitLabel
                        );

        NotificationUtils.showGoalReached(
                context,
                message
        );
    }
}
