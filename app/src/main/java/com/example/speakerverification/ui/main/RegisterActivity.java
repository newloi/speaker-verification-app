package com.example.speakerverification.ui.main;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;

import com.example.speakerverification.R;
import com.example.speakerverification.databinding.ActivityRegisterBinding;

import dagger.hilt.android.AndroidEntryPoint;
import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;

@AndroidEntryPoint
@FieldDefaults(level = AccessLevel.PRIVATE)
public class RegisterActivity extends AppCompatActivity {

    ActivityRegisterBinding binding;
    RegisterViewModel viewModel;

    final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    startEnroll();
                } else {
                    Toast.makeText(this, R.string.mic_require, Toast.LENGTH_SHORT).show();
                }
            });

    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        binding = ActivityRegisterBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        setSupportActionBar(binding.toolbar);
        binding.toolbar.setNavigationOnClickListener(v -> finish());

        viewModel = new ViewModelProvider(this).get(RegisterViewModel.class);

        Intent intent = getIntent();
        if(intent != null && intent.hasExtra("SPEAKER_ID")) {
            String speakerId = intent.getStringExtra("SPEAKER_ID");
            String fullName = intent.getStringExtra("SPEAKER_FULL_NAME");
            String studentId = intent.getStringExtra("SPEAKER_STUDENT_ID");
            float[] voiceEmbedding = intent.getFloatArrayExtra("SPEAKER_VOICE_EMBEDDING");

            viewModel.setUpdateMode(speakerId, studentId, fullName, voiceEmbedding);
            binding.toolbar.setTitle("Cập nhật hồ sơ");
            binding.saveButton.setText("Cập nhật");
            binding.idEditText.setText(viewModel.studentId.getValue());
            binding.nameEditText.setText(viewModel.fullName.getValue());
        } else {
            binding.toolbar.setTitle(R.string.register_voice);
            binding.saveButton.setText(R.string.save);
        }

        binding.idEditText.addTextChangedListener(new TextWatcher() {
            @Override
            public void afterTextChanged(Editable editable) {
                viewModel.onStudentIdChange(editable.toString());
            }
            @Override
            public void beforeTextChanged(CharSequence charSequence, int i, int i1, int i2) {}
            @Override
            public void onTextChanged(CharSequence charSequence, int i, int i1, int i2) {}
        });

        binding.nameEditText.addTextChangedListener(new TextWatcher() {
            @Override
            public void afterTextChanged(Editable editable) {
                viewModel.onNameChange(editable.toString());
            }
            @Override
            public void beforeTextChanged(CharSequence charSequence, int i, int i1, int i2) {}
            @Override
            public void onTextChanged(CharSequence charSequence, int i, int i1, int i2) {}
        });

        binding.micAnimation.setOnClickListener(view -> {
            checkPermissionAndStartEnroll();
        });
        binding.micAnimation.setClickable(false);

        binding.saveButton.setOnClickListener(view -> {
            viewModel.saveProfile();
            binding.micAnimation.cancelAnimation();
        });

        binding.resetButton.setOnClickListener(view -> {
            binding.idEditText.setEnabled(true);
            binding.idEditText.setText("");
            binding.nameEditText.setEnabled(true);
            binding.nameEditText.setText("");
            binding.micAnimation.cancelAnimation();
            binding.saveButton.setEnabled(false);
        });

        viewModel.isInitialized.observe(this, isInitialized -> {
            binding.loadingOverlay.setVisibility(isInitialized ? View.GONE : View.VISIBLE);
        });
        viewModel.isLoading.observe(this, isLoading -> {
            binding.loadingOverlay.setVisibility(isLoading ? View.VISIBLE : View.GONE);

        });

        viewModel.isFilled.observe(this, isFilled -> {
            if(isFilled) {
                binding.micAnimation.setClickable(true);
                binding.micAnimation.setAlpha(1.0f);
            } else {
                binding.micAnimation.setClickable(false);
                binding.micAnimation.setAlpha(0.5f);
            }
        });


        viewModel.isRecording.observe(this, isRecording -> {
            if(isRecording) {
                binding.micAnimation.playAnimation();
                binding.instructionText.setText(R.string.recording_text);
            }
            else {
                binding.idEditText.setEnabled(true);
                binding.nameEditText.setEnabled(true);
                binding.micAnimation.cancelAnimation();
                binding.instructionText.setText(R.string.register_instruction);
            }
        });

        viewModel.canSend.observe(this, canSave -> {
                binding.saveButton.setEnabled(canSave);
        });

        viewModel.sendSuccess.observe(this, sendSuccess -> {
            if(sendSuccess) {
                binding.idEditText.setEnabled(true);
                binding.idEditText.setText("");
                binding.nameEditText.setEnabled(true);
                binding.nameEditText.setText("");
                Toast.makeText(this, R.string.register_success, Toast.LENGTH_SHORT).show();
            }
        });

        viewModel.updateSuccess.observe(this, updateSuccess -> {
            if(updateSuccess) {
                Toast.makeText(this, R.string.update_success, Toast.LENGTH_SHORT).show();
                finish();
            }
        });

        viewModel.nameError.observe(this, nameError ->
                binding.nameErrorText.setVisibility(nameError ? View.VISIBLE : View.GONE)
        );

        viewModel.errorText.observe(this, errorText -> {
            Toast.makeText(this, viewModel.errorText.getValue(), Toast.LENGTH_SHORT).show();
        });
    }

    private void checkPermissionAndStartEnroll() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED) {
            startEnroll();
        } else {
            requestPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO);
        }
    }

    private void startEnroll() {
        binding.idEditText.setEnabled(false);
        binding.nameEditText.setEnabled(false);
        binding.resetButton.setEnabled(true);
        viewModel.startEnroll();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        viewModel.stopRecording();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.register_toolbar_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();

        if (id == R.id.action_list_speakers) {
            Intent intent = new Intent(
                    RegisterActivity.this,
                    SpeakerListActivity.class
            );
            startActivity(intent);
            return true;
        }

        return super.onOptionsItemSelected(item);
    }
}
