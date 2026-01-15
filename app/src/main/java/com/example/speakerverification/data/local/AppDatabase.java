package com.example.speakerverification.data.local;

import androidx.room.Database;
import androidx.room.RoomDatabase;
import androidx.room.TypeConverters;

import com.example.speakerverification.data.local.dao.SpeakerDao;
import com.example.speakerverification.data.local.entity.AppSetting;
import com.example.speakerverification.data.local.entity.Speaker;

@Database(entities = {Speaker.class, AppSetting.class}, version = 2, exportSchema = false)
@TypeConverters({Converters.class})
public abstract class AppDatabase extends RoomDatabase {
    public abstract SpeakerDao speakerDao();
}