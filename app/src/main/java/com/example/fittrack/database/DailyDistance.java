package com.example.fittrack.database;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "daily_distance")
public class DailyDistance {

    @PrimaryKey(autoGenerate = true)
    public int id;

    public String date;        // yyyy-MM-dd
    public float distanceKm;   // km đã đi trong ngày

    public DailyDistance(String date, float distanceKm) {
        this.date = date;
        this.distanceKm = distanceKm;
    }
}
