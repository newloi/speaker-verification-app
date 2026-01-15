package com.example.speakerverification.di;

import android.content.Context;

import androidx.room.Room;

import com.example.speakerverification.BuildConfig;
import com.example.speakerverification.data.local.AppDatabase;
import com.example.speakerverification.data.local.dao.SpeakerDao;
import com.example.speakerverification.service.ApiService;

import javax.inject.Singleton;

import dagger.Module;
import dagger.Provides;
import dagger.hilt.InstallIn;
import dagger.hilt.android.qualifiers.ApplicationContext;
import dagger.hilt.components.SingletonComponent;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

@Module
@InstallIn(SingletonComponent.class)
public class Injector {

    @Provides
    @Singleton
    public AppDatabase appDatabase(@ApplicationContext Context context) {
        return Room.databaseBuilder(context, AppDatabase.class, "speaker_db")
                .fallbackToDestructiveMigration(true)
                .build();
    }

    @Provides
    @Singleton
    public Retrofit retrofit() {
        return new Retrofit.Builder()
                .baseUrl(BuildConfig.API_URL)
                .addConverterFactory(GsonConverterFactory.create())
                .build();
    }

    @Provides
    @Singleton
    public ApiService apiService(Retrofit retrofit) {
        return retrofit.create(ApiService.class);
    }


    @Provides
    public SpeakerDao speakerDao(AppDatabase db) {
        return db.speakerDao();
    }

}
