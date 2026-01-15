package com.example.speakerverification.service;

import android.annotation.SuppressLint;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.os.IBinder;
import android.provider.Settings;
import android.util.Log;

import androidx.annotation.Nullable;

import com.example.speakerverification.BuildConfig;
import com.example.speakerverification.data.local.entity.Speaker;
import com.example.speakerverification.data.repository.SpeakerRepository;
import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;

import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallbackExtended;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import javax.inject.Inject;

import dagger.hilt.android.AndroidEntryPoint;
import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;

@AndroidEntryPoint
@FieldDefaults(level = AccessLevel.PRIVATE)
public class MqttService extends Service {
    ConnectivityManager connectivityManager;
    ConnectivityManager.NetworkCallback networkCallback;
    MqttClient mqttClient;
    final String BROKER_URL = BuildConfig.BROKER_URL;
    final String USERNAME = BuildConfig.BROKER_USERNAME;
    final String PASSWORD = BuildConfig.BROKER_PASSWORD;
    @Inject
    protected SpeakerRepository repository;
    ExecutorService executor = Executors.newSingleThreadExecutor();

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        Log.d("MqttService", "Service started");
        if (mqttClient!= null && !mqttClient.isConnected()) {
            connect();
        }
        return START_STICKY;
    }

    @SuppressLint("HardwareIds")
    @Override
    public void onCreate() {
        super.onCreate();
        try {
            mqttClient = new MqttClient(BROKER_URL,
                                        Settings.Secure.getString(getContentResolver(), Settings.Secure.ANDROID_ID),
                                        new MemoryPersistence());
        } catch (MqttException e) {
            Log.e("MqttService", "Init mqtt client error");
        }

        mqttClient.setCallback(new MqttCallbackExtended() {
            @Override
            public void connectComplete (boolean reconnect, String serverURI) {
                Log.d("MqttService", "MqttService connected");
                try {
                    mqttClient.subscribe("speaker/#", 0);
                } catch (MqttException e) {
                    Log.e("MqttService", "Subscribe error");
                }
            }

            @Override
            public void connectionLost(Throwable cause) {
                Log.e("MqttService", "Connection lost", cause);
            }

            @Override
            public void messageArrived(String topic, MqttMessage message) throws Exception {
                Log.d("MqttService", "Message arrived from topic: " + topic);

                if(message == null || message.getPayload().length == 0) {
                    String[] split = topic.split("/");
                    if(split.length == 2 && split[0].equals("speaker")) {
                        executor.execute(() -> repository.delete(repository.getSpeakerById(split[1])));
                    }
                    return;
                }

                String payload = new String(message.getPayload());

                Gson gson = new Gson();
                Speaker newSpeaker = null;
                try {
                    newSpeaker = gson.fromJson(payload, Speaker.class);
                } catch (JsonSyntaxException e) {
                    return;
                }

                Speaker finalNewSpeaker = newSpeaker;
                executor.execute(() -> {
                    Speaker speaker = repository.getSpeakerById(finalNewSpeaker.getId());
                    if(speaker == null) {
                        repository.insert(finalNewSpeaker);
                    } else {
                        if(finalNewSpeaker.getVersion() > speaker.getVersion()) repository.insert(finalNewSpeaker);
                    }
                });
            }

            @Override
            public void deliveryComplete(IMqttDeliveryToken token) {}
        });

        connectivityManager = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        networkCallback = new ConnectivityManager.NetworkCallback() {
            @Override
            public void onAvailable(android.net.Network network) {
                Log.d("MqttService", "Da co Internet");
                if(mqttClient != null && !mqttClient.isConnected()) connect();
            }

            @Override
            public void onLost(android.net.Network network) {
                Log.d("MqttService", "Khong co Internet");
            }
        };

        NetworkRequest networkRequest = new NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build();
        connectivityManager.registerNetworkCallback(networkRequest, networkCallback);
    }

    private void connect() {
        MqttConnectOptions options = new MqttConnectOptions();
        options.setUserName(USERNAME);
        options.setPassword(PASSWORD.toCharArray());
        options.setAutomaticReconnect(true);
        options.setCleanSession(false);
        options.setConnectionTimeout(10);
        options.setKeepAliveInterval(120);

        try {
            mqttClient.connect(options);
        } catch (MqttException e) {
            Log.e("MqttService", "Connect error");
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (mqttClient != null && mqttClient.isConnected()) {
            try {
                mqttClient.disconnect();
            } catch (MqttException e) {
                Log.e("MqttService", "Disconnect error");
            }
        }
        Log.d("MqttService", "MqttService destroyed");
    }

}
