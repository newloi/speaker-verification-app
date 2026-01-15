package com.example.speakerverification.data.repository;

import androidx.lifecycle.LiveData;

import com.example.speakerverification.data.local.dao.SpeakerDao;
import com.example.speakerverification.data.local.entity.AppSetting;
import com.example.speakerverification.data.local.entity.Speaker;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import javax.inject.Inject;
import javax.inject.Singleton;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.experimental.NonFinal;

@Singleton
@RequiredArgsConstructor(onConstructor_ = {@Inject})
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class SpeakerRepository {

    SpeakerDao speakerDao;

    ExecutorService executor = Executors.newSingleThreadExecutor();

    public void insert(Speaker speaker) {
        executor.execute(() -> speakerDao.insert(speaker));
    }

    public void insertAll(List<Speaker> speakerList) { executor.execute(() -> speakerDao.insertAll(speakerList));}

    public void delete(Speaker speaker) {executor.execute(() -> speakerDao.delete(speaker));}

    public Speaker getSpeakerById(String id) {
        return speakerDao.getSpeakerById(id);
    }

    public LiveData<List<Speaker>> getAllSpeakers() {
        return speakerDao.getAllSpeakers();
    }

    public void deleteOrphans(List<String> apiIds) { executor.execute(() -> speakerDao.deleteOrphans(apiIds)); }

    public AppSetting getSettings() {
        return speakerDao.getSettings();
    }

    public void saveSettings(AppSetting settings) {
        executor.execute(() -> speakerDao.saveSettings(settings));
    }

}
