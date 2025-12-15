package com.example.fittrack;

import android.content.Intent;
import android.os.Build;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.example.fittrack.service.TrackingService;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.example.fittrack.chatbot.ChatBotBottomSheetFragment;

public class MainActivity extends AppCompatActivity {

    private BottomNavigationView bottomNav;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // 🔥 START FOREGROUND SERVICE
        Intent serviceIntent = new Intent(this, TrackingService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent);
        } else {
            startService(serviceIntent);
        }

        bottomNav = findViewById(R.id.bottom_nav);

        // --- PHẦN TÍCH HỢP CHATBOT (Mới thêm) ---
        FloatingActionButton fabChat = findViewById(R.id.fabChatBot);
        fabChat.setOnClickListener(v -> {
            // Mở khung chat khi ấn nút
            // Lưu ý: Đảm bảo bạn đã import đúng ChatBotBottomSheetFragment từ package cũ hoặc đã copy nó sang đây
            ChatBotBottomSheetFragment chatBot = new ChatBotBottomSheetFragment();
            chatBot.show(getSupportFragmentManager(), "ChatBotTag");
        });
        // -----------------------------------------

        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, new HomeFragment())
                .commit();

        bottomNav.setOnItemSelectedListener(item -> {
            Fragment f = null;

            if (item.getItemId() == R.id.nav_home) f = new HomeFragment();
            else if (item.getItemId() == R.id.nav_stats) f = new StatsFragment();
            else if (item.getItemId() == R.id.nav_workout) f = new WorkoutFragment();
            else if (item.getItemId() == R.id.nav_settings) f = new SettingsFragment();

            if (f != null) {
                getSupportFragmentManager()
                        .beginTransaction()
                        .replace(R.id.fragment_container, f)
                        .commit();
            }
            return true;
        });

        bottomNav.setSelectedItemId(R.id.nav_home);
    }
}