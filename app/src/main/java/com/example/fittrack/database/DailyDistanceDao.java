package com.example.fittrack.database;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface DailyDistanceDao {

    @Insert
    void insert(DailyDistance record);

    @Update
    void update(DailyDistance record);

    @Query("SELECT * FROM daily_distance WHERE date = :date LIMIT 1")
    DailyDistance getByDate(String date);

    @Query("SELECT * FROM daily_distance ORDER BY id DESC LIMIT 7")
    List<DailyDistance> getLast7Days();

    @Query("SELECT SUM(distanceKm) FROM daily_distance")
    Float getTotalDistance();
}
