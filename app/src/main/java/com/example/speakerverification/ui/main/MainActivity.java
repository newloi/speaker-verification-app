package com.example.speakerverification.ui.main;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.example.speakerverification.databinding.ActivityMainBinding;
import com.example.speakerverification.service.MqttService;

import dagger.hilt.android.AndroidEntryPoint;
import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;

@AndroidEntryPoint
@FieldDefaults(level = AccessLevel.PRIVATE)
public class MainActivity extends AppCompatActivity {

    ActivityMainBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        Intent mqttServiceIntent = new Intent(this, MqttService.class);
        startService(mqttServiceIntent);

        binding.registerVoiceButton.setOnClickListener(view -> {
            Intent intent = new Intent(MainActivity.this, RegisterActivity.class);
            startActivity(intent);
        });

        binding.verifyVoiceButton.setOnClickListener(view -> {
            Intent intent = new Intent(MainActivity.this, VerifyActivity.class);
            startActivity(intent);
        });
    }
}