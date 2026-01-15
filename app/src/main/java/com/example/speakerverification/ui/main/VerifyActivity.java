package com.example.speakerverification.ui.main;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;

import com.example.speakerverification.R;
import com.example.speakerverification.databinding.ActivityVerifyBinding;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.slider.Slider;

import java.util.Locale;

import dagger.hilt.android.AndroidEntryPoint;
import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;

@AndroidEntryPoint
@FieldDefaults(level = AccessLevel.PRIVATE)
public class VerifyActivity extends AppCompatActivity {

    ActivityVerifyBinding binding;
    VerifyViewModel viewModel;

    final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    startVerify();
                } else {
                    Toast.makeText(this, "Cần quyền Micro để thu âm giọng nói", Toast.LENGTH_SHORT).show();
                }
            });

    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = com.example.speakerverification.databinding.ActivityVerifyBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        binding.toolbar.setNavigationOnClickListener(v -> finish());

        viewModel = new ViewModelProvider(this).get(VerifyViewModel.class);

        binding.recordButton.setOnClickListener(view -> {
            checkPermissionAndStartVerify();
        });

        viewModel.isLoading.observe(this, isLoading -> {
            binding.loadingOverlay.setVisibility(isLoading || Boolean.FALSE.equals(viewModel.isInitialized.getValue()) ? View.VISIBLE : View.GONE);
        });

        viewModel.isInitialized.observe(this, isInitialized -> {
            binding.loadingOverlay.setVisibility(!isInitialized || Boolean.TRUE.equals(viewModel.isLoading.getValue()) ? View.VISIBLE : View.GONE);
        });

        viewModel.isRecording.observe(this, isRecording -> {
            binding.recordButton.setEnabled(!isRecording);
            if (isRecording) {
                binding.resultCard.setVisibility(View.GONE);
                binding.voiceWaveAnimation.playAnimation();
            } else {
                binding.voiceWaveAnimation.pauseAnimation();
            }
        });

        viewModel.targetSpeaker.observe(this, speaker -> {
            if (Boolean.TRUE.equals(viewModel.isRecording.getValue())) {
                return;
            }

            if (speaker == null) {
                binding.userNameText.setText(getString(R.string.nobody_result));
                binding.resultCard.setVisibility(View.VISIBLE);
                binding.matchScoreText.setVisibility(View.GONE);
            } else {
                binding.resultCard.setVisibility(View.VISIBLE);
                binding.userNameText.setText(getString(R.string.speaker,
                        speaker.getFullName(),
                        speaker.getStudentId()));
                binding.matchScoreText.setVisibility(View.VISIBLE);
                binding.matchScoreText.setText(String.format(Locale.US,
                        "Độ khớp: %.2f%%",
                        viewModel.score.getValue() * 100));
            }
        });

        viewModel.score.observe(this, score -> {
            if (score == 0f) binding.resultCard.setVisibility(View.GONE);
        });

        viewModel.syncMessage.observe(this, message -> {
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
        });

        viewModel.threshold.observe(this, threshold -> {
            float newThreshold = threshold * 100;
            binding.thresholdSlider.setValue(newThreshold);
            binding.tvSliderValue.setText(String.format(Locale.US,
                    "Nhận diện khi độ khớp vượt mức: %.0f%%",
                    newThreshold));
        });

        binding.thresholdSlider.addOnChangeListener((slider, value, fromUser) -> {
            if(fromUser)
                viewModel.setThreshold(value / 100f);
        });
    }

    private void checkPermissionAndStartVerify() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            startVerify();
        } else {
            requestPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO);
        }
    }

    private void startVerify() {
        viewModel.resetProfile();
        viewModel.startVerify();
        binding.voiceWaveAnimation.playAnimation();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.verify_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.action_sync) {
            viewModel.syncData();
            return true;
        } else if (item.getItemId() == R.id.action_set_threshold) {
            binding.thresholdCard.setVisibility(binding.thresholdCard.getVisibility() == View.VISIBLE
                    ? View.GONE
                    : View.VISIBLE);
            return true;
        }

        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        viewModel.stopRecording();
    }

}
