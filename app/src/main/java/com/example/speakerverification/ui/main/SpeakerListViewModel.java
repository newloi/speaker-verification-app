package com.example.speakerverification.ui.main;

import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.speakerverification.dto.response.ApiResponse;
import com.example.speakerverification.dto.response.SpeakerResponse;
import com.example.speakerverification.service.ApiService;

import java.util.ArrayList;
import java.util.List;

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
public class SpeakerListViewModel extends ViewModel {
    ApiService apiService;
    MutableLiveData<List<SpeakerResponse>> _allSpeakers = new MutableLiveData<>();
    @NonFinal
    List<SpeakerResponse> originalSpeakerList;
    MutableLiveData<Boolean> _isLoading = new MutableLiveData<>(false);
    MutableLiveData<Boolean> _deleteSuccess = new MutableLiveData<>();
    MutableLiveData<String> _messageError = new MutableLiveData<>();
    public LiveData<List<SpeakerResponse>> allSpeakers = _allSpeakers;
    public LiveData<Boolean> isLoading = _isLoading;
    public LiveData<Boolean> deleteSuccess = _deleteSuccess;
    public LiveData<String> messageError = _messageError;

    @Inject
    public SpeakerListViewModel(ApiService apiService) {
        this.apiService = apiService;

        loadAllSpeakers();
    }

    protected void loadAllSpeakers() {
        _isLoading.setValue(true);

        apiService.getAllSpeakerResponses().enqueue(new Callback<>() {
            @Override
            public void onResponse(Call<ApiResponse<List<SpeakerResponse>>> call, Response<ApiResponse<List<SpeakerResponse>>> response) {
                if(response.isSuccessful()) {
                    originalSpeakerList = response.body().getData();
                    _allSpeakers.setValue(originalSpeakerList);
                } else {
                    _messageError.setValue("Có lỗi xảy ra khi tải danh sách hồ sơ");
                }

                _isLoading.setValue(false);
            }

            @Override
            public void onFailure(Call<ApiResponse<List<SpeakerResponse>>> call, Throwable throwable) {
                Log.e("SpeakerVerification", "Failure: " + throwable);
                _isLoading.setValue(false);
                _messageError.setValue("Có lỗi xảy ra khi tải danh sách hồ sơ");
            }
        });
    }


    public void delete(String speakerId) {
        _isLoading.setValue(true);

        apiService.deleteSpeaker(speakerId).enqueue(new Callback<>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                if(response.isSuccessful()) {
                    loadAllSpeakers();
                } else {
                    _isLoading.postValue(false);
                    _messageError.setValue("Có lỗi xảy ra khi xóa hồ sơ");
                }
                _deleteSuccess.postValue(response.isSuccessful());
            }

            @Override
            public void onFailure(Call<Void> call, Throwable throwable) {
                _deleteSuccess.postValue(false);
                _isLoading.postValue(false);
            }
        });
    }

    public void searchSpeakers(String query) {
        if(query == null || query.isBlank()) {
            _allSpeakers.setValue(originalSpeakerList);
        } else {
            List<SpeakerResponse> filteredList = new ArrayList<>();
            String lowerCaseQuery = query.toLowerCase().trim();
            for (SpeakerResponse speaker : originalSpeakerList) {
                if (speaker.getFullName().toLowerCase().contains(lowerCaseQuery) ||
                        (speaker.getStudentId() != null &&
                                speaker.getStudentId().toLowerCase().contains(lowerCaseQuery)
                        )
                ) {
                    filteredList.add(speaker);
                }
            }
            _allSpeakers.setValue(filteredList);
        }
    }
}
