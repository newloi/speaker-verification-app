package com.example.speakerverification.ui.main;

import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModel;

import com.example.speakerverification.data.local.entity.AppSetting;
import com.example.speakerverification.data.local.entity.Speaker;
import com.example.speakerverification.data.repository.SpeakerRepository;
import com.example.speakerverification.dto.response.ApiResponse;
import com.example.speakerverification.service.ApiService;
import com.example.speakerverification.service.SpeakerVerifierService;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;
import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;
import lombok.experimental.NonFinal;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

@HiltViewModel
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class VerifyViewModel extends ViewModel {
    ApiService apiService;
    SpeakerRepository speakerRepository;
    SpeakerVerifierService speakerVerifierService;
    ExecutorService executor = Executors.newSingleThreadExecutor();
    MutableLiveData<Boolean> _isLoading = new MutableLiveData<>(false);
    MutableLiveData<Speaker> _targetSpeaker = new MutableLiveData<>(null);
    MutableLiveData<Boolean> _isRecording = new MutableLiveData<>(false);
    MutableLiveData<Float> _score = new MutableLiveData<>(0f);
    MutableLiveData<String> _syncMessage = new MutableLiveData<>();
    MediatorLiveData<Float> _threshold = new MediatorLiveData<>();
    @NonFinal
    AppSetting currentSetting;
    @NonFinal
    LiveData<List<Speaker>> speakers = new MediatorLiveData<>();
    @NonFinal
    List<float[]> embeddings;
    public LiveData<Boolean> isLoading = _isLoading;
    public LiveData<Speaker> targetSpeaker = _targetSpeaker;
    public LiveData<Boolean> isRecording = _isRecording;
    public LiveData<Float> score = _score;
    @NonFinal
    public LiveData<Boolean> isInitialized;
    public LiveData<String> syncMessage = _syncMessage;
    public LiveData<Float> threshold = _threshold;
    @NonFinal
    Observer<List<Speaker>> speakerListObserver;

    @Inject
    public VerifyViewModel(SpeakerVerifierService speakerVerifierService,
                           SpeakerRepository speakerRepository,
                           ApiService apiService) {
        this.speakerRepository = speakerRepository;
        this.speakerVerifierService = speakerVerifierService;
        this.apiService = apiService;
        isInitialized = speakerVerifierService.getIsModelLoaded();

        loadProfilesAndSettings();
    }

    private void loadProfilesAndSettings() {
        _isLoading.setValue(true);

        executor.execute(() -> {
            AppSetting setting = speakerRepository.getSettings();
            if (setting == null) {
                setting = new AppSetting();
                speakerRepository.saveSettings(setting);
            }
            _threshold.postValue(setting.getVerificationThreshold());
        });

        speakers = speakerRepository.getAllSpeakers();
        speakerListObserver = speakerList -> {
            Log.d("SpeakerVerification", "DB updated");

            embeddings = speakerList.stream()
                    .map(Speaker::getVoiceEmbedding)
                    .collect(Collectors.toList());

            _isLoading.setValue(false);
        };
        speakers.observeForever(speakerListObserver);
    }

    public void startVerify() {
        _score.setValue(0f);
        _isRecording.setValue(true);
        executor.execute(() -> {
            short[] rawAudioData = speakerVerifierService.startRecording(3);
            _isRecording.postValue(false);

            float[] embedding = speakerVerifierService.getEmbedding(rawAudioData);

            float maxScore = 0f;
            int index = 0;
            for (int i = 0; i < embeddings.size(); i++) {
                float score = speakerVerifierService.verify(embedding, embeddings.get(i));
                if (score > maxScore) {
                    maxScore = score;
                    index = i;
                }
            }

            if (maxScore > _threshold.getValue()) {
                _score.postValue(maxScore);
                _targetSpeaker.postValue(speakers.getValue().get(index));
            } else {
                _targetSpeaker.postValue(null);
            }
        });
    }

    public void resetProfile() {
        _targetSpeaker.setValue(null);
    }

    public void stopRecording() {
        speakerVerifierService.stopRecording();
    }

    public void syncData() {
        _isLoading.setValue(true);
        apiService.getAllSpeakers().enqueue(new Callback<>() {
            @Override
            public void onResponse(Call<ApiResponse<List<Speaker>>> call, Response<ApiResponse<List<Speaker>>> response) {
                if (response.isSuccessful()) {
                    List<Speaker> newSpeakerList = response.body().getData();
                    speakerRepository.insertAll(newSpeakerList);

                    List<String> apiIds = newSpeakerList.stream()
                            .map(Speaker::getId).collect(Collectors.toList());
                    speakerRepository.deleteOrphans(apiIds);

                    _syncMessage.setValue("Đồng bộ dữ liệu thành công");
                } else {
                    _syncMessage.setValue("Đồng bộ dữ liệu thất bại");
                }

                _isLoading.setValue(false);
            }

            @Override
            public void onFailure(Call<ApiResponse<List<Speaker>>> call, Throwable throwable) {
                Log.e("SpeakerVerification", "Failure: " + throwable);
                _isLoading.setValue(false);
                _syncMessage.setValue("Đồng bộ dữ liệu thất bại");
            }
        });
    }

    public void setThreshold(float newThresholdValue) {
        if(newThresholdValue != _threshold.getValue()) {
            speakerRepository.saveSettings(AppSetting.builder()
                            .id(1)
                            .verificationThreshold(newThresholdValue)
                            .build());
            _threshold.setValue(newThresholdValue);
        }
    }


    @Override
    protected void onCleared() {
        super.onCleared();

        if (speakers != null && speakerListObserver != null) {
            speakers.removeObserver(speakerListObserver);
        }

        executor.shutdown();
    }

}
