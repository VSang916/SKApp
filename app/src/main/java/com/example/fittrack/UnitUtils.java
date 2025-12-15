package com.example.fittrack;

import android.content.Context;
import android.content.SharedPreferences;

public class UnitUtils {

    private static final float KM_TO_M = 1000f;

    private static String getUnit(Context context) {
        SharedPreferences prefs =
                context.getSharedPreferences("settings_pref", Context.MODE_PRIVATE);
        return prefs.getString("unit", "km");
    }

    // km -> km hoặc m (chỉ để HIỂN THỊ)
    public static float convertDistance(Context context, float km) {
        return getUnit(context).equals("m")
                ? km * KM_TO_M
                : km;
    }

    // Nhãn đơn vị
    public static String getUnitLabel(Context context) {
        return getUnit(context).equals("m") ? "m" : "km";
    }

    // 🔥 HỖ TRỢ NHẬP LIỆU: m → km
    public static float inputToKm(Context context, float input) {
        return getUnit(context).equals("m")
                ? input / KM_TO_M
                : input;
    }
}
