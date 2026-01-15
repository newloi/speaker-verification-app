package com.example.speakerverification.service;

import com.example.speakerverification.BuildConfig;
import com.example.speakerverification.data.local.entity.Speaker;
import com.example.speakerverification.dto.request.SpeakerRequest;
import com.example.speakerverification.dto.response.ApiResponse;
import com.example.speakerverification.dto.response.SpeakerResponse;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.Headers;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;

public interface ApiService {
    @Headers("X-API-KEY: " + BuildConfig.POST_API_KEY)
    @POST("/speakers")
    Call<ApiResponse<SpeakerResponse>> createSpeaker(@Body SpeakerRequest request);

    @Headers("X-API-KEY: " + BuildConfig.GET_API_KEY)
    @GET("/speakers")
    Call<ApiResponse<List<SpeakerResponse>>> getAllSpeakerResponses();

    @Headers("X-API-KEY: " + BuildConfig.GET_API_KEY)
    @GET("/speakers")
    Call<ApiResponse<List<Speaker>>> getAllSpeakers();

    @Headers("X-API-KEY: " + BuildConfig.PUT_API_KEY)
    @PUT("/speakers/{id}")
    Call<ApiResponse<SpeakerResponse>> updateSpeaker(@Path("id") String id, @Body SpeakerRequest request);

    @Headers("X-API-KEY: " + BuildConfig.DELETE_API_KEY)
    @DELETE("/speakers/{id}")
    Call<Void> deleteSpeaker(@Path("id") String id);

}
