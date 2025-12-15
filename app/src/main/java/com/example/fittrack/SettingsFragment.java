package com.example.fittrack;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.fragment.app.Fragment;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Switch;
import android.widget.TextView;

public class SettingsFragment extends Fragment {

    private SharedPreferences prefs;

    public SettingsFragment() {}

    @Override
    public View onCreateView(
            LayoutInflater inflater,
            ViewGroup container,
            Bundle savedInstanceState
    ) {

        View view = inflater.inflate(R.layout.fragment_settings, container, false);

        prefs = requireContext().getSharedPreferences(
                "settings_pref",
                Context.MODE_PRIVATE
        );

        // ===== ĐƠN VỊ QUÃNG ĐƯỜNG =====
        TextView unitText = view.findViewById(R.id.unitText);
        Switch unitSwitch = view.findViewById(R.id.unitSwitch);

        String unit = prefs.getString("unit", "km");
        boolean isMiles = unit.equals("m");

        unitSwitch.setChecked(isMiles);
        unitText.setText(isMiles ? "m" : "km");

        unitSwitch.setOnCheckedChangeListener((b, checked) -> {
            String newUnit = checked ? "m" : "km";
            unitText.setText(newUnit);
            prefs.edit().putString("unit", newUnit).apply();
        });

        // ===== NHẮC NHỞ =====
        TextView notifyText = view.findViewById(R.id.notifyText);
        Switch notifySwitch = view.findViewById(R.id.notifySwitch);

        boolean notify = prefs.getBoolean("notify", true);
        notifySwitch.setChecked(notify);
        notifyText.setText(notify ? "Bật" : "Tắt");

        notifySwitch.setOnCheckedChangeListener((b, checked) -> {
            notifyText.setText(checked ? "Bật" : "Tắt");
            prefs.edit().putBoolean("notify", checked).apply();
        });

        // ===== CHỦ ĐỀ =====
        TextView themeText = view.findViewById(R.id.themeText);
        Switch themeSwitch = view.findViewById(R.id.themeSwitch);

        boolean dark = prefs.getBoolean("dark_mode", false);
        themeSwitch.setChecked(dark);
        themeText.setText(dark ? "Tối" : "Sáng");

        themeSwitch.setOnCheckedChangeListener((b, checked) -> {
            themeText.setText(checked ? "Tối" : "Sáng");
            prefs.edit().putBoolean("dark_mode", checked).apply();

            AppCompatDelegate.setDefaultNightMode(
                    checked
                            ? AppCompatDelegate.MODE_NIGHT_YES
                            : AppCompatDelegate.MODE_NIGHT_NO
            );
        });

        return view;
    }
}
