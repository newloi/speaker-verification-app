package com.example.speakerverification.ui.main;

import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.speakerverification.R;
import com.example.speakerverification.dto.request.SpeakerRequest;
import com.example.speakerverification.dto.response.ApiResponse;
import com.example.speakerverification.dto.response.SpeakerResponse;
import com.example.speakerverification.service.ApiService;
import com.example.speakerverification.service.SpeakerVerifierService;
import com.google.gson.Gson;

import java.io.IOException;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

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
public class RegisterViewModel extends ViewModel {

    ApiService apiService;
    SpeakerVerifierService speakerVerifierService;
    ExecutorService executor = Executors.newSingleThreadExecutor();
    @NonFinal
    short[] rawAudioData;
    MutableLiveData<String> _studentId = new MutableLiveData<>("");
    MutableLiveData<String> _fullName = new MutableLiveData<>("");
    MutableLiveData<Boolean> _isFilled = new MutableLiveData<>(false);
    MutableLiveData<Boolean> _isRecording = new MutableLiveData<>(false);
    MutableLiveData<Boolean> _canSend = new MutableLiveData<>(false);
    MutableLiveData<Boolean> _sendSuccess = new MutableLiveData<>();
    MutableLiveData<Boolean> _updateSuccess = new MutableLiveData<>();
    MutableLiveData<Boolean> _isLoading = new MutableLiveData<>(false);
    MutableLiveData<Boolean> _nameError = new MutableLiveData<>(false);
    MutableLiveData<String> _errorText = new MutableLiveData<>();
    public LiveData<Boolean> isFilled = _isFilled;
    public LiveData<Boolean> isLoading = _isLoading;
    @NonFinal
    public LiveData<Boolean> isInitialized;
    public LiveData<Boolean> isRecording = _isRecording;
    public LiveData<Boolean> canSend = _canSend;
    public LiveData<Boolean> sendSuccess = _sendSuccess;
    public LiveData<Boolean> updateSuccess = _updateSuccess;
    public LiveData<String> studentId = _studentId;
    public LiveData<String> fullName = _fullName;
    public LiveData<Boolean> nameError = _nameError;
    public LiveData<String> errorText = _errorText;
    @NonFinal
    boolean isUpdateMode = false;
    @NonFinal
    String speakerIdToUpdate = null;
    @NonFinal
    float[] voiceEmbedding = null;

    @Inject
    public RegisterViewModel(ApiService apiService,
                             SpeakerVerifierService speakerVerifierService) {
        this.apiService = apiService;
        this.speakerVerifierService = speakerVerifierService;
        isInitialized = speakerVerifierService.getIsModelLoaded();
    }

    public void setUpdateMode(String id, String studentId, String fullName, float[] voiceEmbedding) {
        isUpdateMode = true;
        speakerIdToUpdate = id;
        onNameChange(fullName);
        onStudentIdChange(studentId);
        this.voiceEmbedding = voiceEmbedding;
        if(!Objects.isNull(voiceEmbedding) && voiceEmbedding.length != 0) _canSend.setValue(true);
    }

    public void onStudentIdChange(String studentId) {
        this._studentId.setValue(studentId);
        _isFilled.setValue(!studentId.isEmpty());
    }

    public void onNameChange(String name) {
        this._fullName.setValue(name);
        if(!name.isBlank()) _nameError.setValue(false);
    }

    public void startEnroll()  {
        Log.d("SpeakerVerification", "RegisterViewModel: startEnroll");
        _isRecording.setValue(true);
        _canSend.setValue(false);
        executor.execute(() -> {
                rawAudioData = speakerVerifierService.startRecording(5);

                _isRecording.postValue(false);
                _canSend.postValue(true);
                Log.d("SpeakerVerification", "RegisterViewModel: startEnroll done");
        });
    }

    public void saveProfile() {
        if(Objects.requireNonNull(_fullName.getValue()).isBlank()) {
            _nameError.setValue(true);
            return;
        }

        _isLoading.setValue(true);
        if(isUpdateMode) {
            if(rawAudioData != null) voiceEmbedding = speakerVerifierService.getEmbedding(rawAudioData);
            SpeakerRequest request = SpeakerRequest.builder()
                    .studentId(_studentId.getValue())
                    .fullName(_fullName.getValue())
                    .voiceEmbedding(voiceEmbedding)
                    .build();
            apiService.updateSpeaker(speakerIdToUpdate, request).enqueue(new Callback<>() {
                @Override
                public void onResponse(Call<ApiResponse<SpeakerResponse>> call,
                                       Response<ApiResponse<SpeakerResponse>> response) {
                    _isLoading.setValue(false);
                    _updateSuccess.setValue(response.isSuccessful());
                    _canSend.setValue(!response.isSuccessful());
                    if(response.errorBody() != null) {
                        try {
                            String errorJson = response.errorBody().string();

                            Gson gson = new Gson();
                            ApiResponse<?> errorResponse =
                                    gson.fromJson(errorJson, ApiResponse.class);

                            _errorText.setValue(errorResponse.getMessage());
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    }
                }

                @Override
                public void onFailure(Call<ApiResponse<SpeakerResponse>> call, Throwable throwable) {
                    _isLoading.setValue(false);
                    _updateSuccess.setValue(false);
                    _canSend.setValue(true);
                    _errorText.setValue("Có lỗi xảy ra khi cập nhật mẫu giọng nói");
                    Log.e("SpeakerVerification", "Failure: " + throwable);
                }
            });
        } else {
            SpeakerRequest request = SpeakerRequest.builder()
                    .studentId(_studentId.getValue())
                    .fullName(_fullName.getValue())
                    .voiceEmbedding(speakerVerifierService.getEmbedding(rawAudioData))
                    .build();
            apiService.createSpeaker(request).enqueue(new Callback<>() {
                @Override
                public void onResponse(Call<ApiResponse<SpeakerResponse>> call,
                                       Response<ApiResponse<SpeakerResponse>> response) {
                    _isLoading.setValue(false);
                    _sendSuccess.setValue(response.isSuccessful());
                    _canSend.setValue(!response.isSuccessful());
                    if(response.errorBody() != null) {
                        try {
                            String errorJson = response.errorBody().string();

                            Gson gson = new Gson();
                            ApiResponse<?> errorResponse =
                                    gson.fromJson(errorJson, ApiResponse.class);

                            _errorText.setValue(errorResponse.getMessage());
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    }
                }

                @Override
                public void onFailure(Call<ApiResponse<SpeakerResponse>> call, Throwable throwable) {
                    _isLoading.setValue(false);
                    _sendSuccess.setValue(false);
                    _canSend.setValue(true);
                    _errorText.setValue("Có lỗi xảy ra khi đăng ký mẫu giọng nói");
                    Log.e("SpeakerVerification", "Failure: " + throwable);
                }
            });
        }

        Log.d("SpeakerVerification", "RegisterViewModel: save speaker");
    }

    public void stopRecording() {
        speakerVerifierService.stopRecording();
    }

    @Override
    protected void onCleared() {
        super.onCleared();

        executor.shutdown();
    }

}
