package com.example.speakerverification.data.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.example.speakerverification.data.local.entity.AppSetting;
import com.example.speakerverification.data.local.entity.Speaker;

import java.util.List;

@Dao
public interface SpeakerDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(Speaker speaker);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(List<Speaker> speakerList);

    @Delete
    void delete(Speaker speaker);

    @Query("SELECT * FROM speakers WHERE speakers.id = :id")
    Speaker getSpeakerById(String id);


    @Query("SELECT * FROM speakers")
    LiveData<List<Speaker>> getAllSpeakers();

    @Query("DELETE FROM speakers WHERE id NOT IN (:apiIds)")
    void deleteOrphans(List<String> apiIds);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void saveSettings(AppSetting settings);

    @Query("SELECT * FROM app_settings WHERE id = 1")
    AppSetting getSettings();
}
