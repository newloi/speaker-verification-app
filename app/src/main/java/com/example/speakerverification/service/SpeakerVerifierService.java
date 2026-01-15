package com.example.speakerverification.service;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaRecorder;
import android.util.Log;
import android.widget.Toast;

import androidx.core.app.ActivityCompat;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.speakerverification.R;

import org.pytorch.IValue;
import org.pytorch.LiteModuleLoader;
import org.pytorch.Module;
import org.pytorch.Tensor;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import javax.inject.Inject;
import javax.inject.Singleton;

import dagger.hilt.android.qualifiers.ApplicationContext;
import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;
import lombok.experimental.NonFinal;

@Singleton
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class SpeakerVerifierService {
    int SAMPLE_RATE = 16000;
    @NonFinal
    Module module;
    @NonFinal
    Context context;
    @NonFinal
    AudioRecord recorder = null;
    ExecutorService executor = Executors.newSingleThreadExecutor();
    MutableLiveData<Boolean> _isModelLoaded = new MutableLiveData<>(false);

    @Inject
    public SpeakerVerifierService(@ApplicationContext Context context) {
        this.context = context;
        loadModel(this.context);
    }

    private void loadModel(Context context) {
        executor.execute(() -> {
            try {
                // Load model từ assets
                String modelPath = assetFilePath(context, "speechbrain_model.pt");
                module = LiteModuleLoader.load(modelPath);
                _isModelLoaded.postValue(true);
                Log.d("SpeakerVerification", "SpeakerVerifierService: Load model done");
            } catch (IOException e) {
                e.printStackTrace();
                _isModelLoaded.postValue(false);
                Log.e("SpeakerVerification", "SpeakerVerifierService: Load model error");
            }
        });
    }

    public LiveData<Boolean> getIsModelLoaded() {return _isModelLoaded;}

    public static String assetFilePath(Context context, String assetName) throws IOException {
        File file = new File(context.getFilesDir(), assetName);
        if (file.exists() && file.length() > 0) {
            return file.getAbsolutePath();
        }
        try (InputStream is = context.getAssets().open(assetName);
             FileOutputStream os = new FileOutputStream(file)) {
            byte[] buffer = new byte[4 * 1024];
            int read;
            while ((read = is.read(buffer)) != -1) {
                os.write(buffer, 0, read);
            }
            os.flush();
        }
        return file.getAbsolutePath();
    }

    public short[] startRecording(int duration) {
        if (ActivityCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(context, R.string.permission_warning, Toast.LENGTH_SHORT).show();
            return null;
        }

        int bufferSize = SAMPLE_RATE * duration;
        recorder = new AudioRecord(
                MediaRecorder.AudioSource.MIC,
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferSize * 2
        );

        if (recorder.getState() != AudioRecord.STATE_INITIALIZED) {
            Log.e("SpeakerVerification", "SpeakerVerifierService: AudioRecord init failed");
            return null;
        }

        recorder.startRecording();
        short[] buffer = new short[bufferSize];
        recorder.read(buffer, 0, bufferSize);
        recorder.stop();
        recorder.release();

        return buffer;
    }

    public float[] getEmbedding(short[] rawAudioData) {
        float[] floatInput = new float[rawAudioData.length];
        for (int i = 0; i < rawAudioData.length; i++) {
            floatInput[i] = rawAudioData[i] / 32768.0f;
        }

        long[] shape = new long[]{1, floatInput.length};
        Tensor inputTensor = Tensor.fromBlob(floatInput, shape);

        IValue output = module.forward(IValue.from(inputTensor));
        Tensor outputTensor = output.toTensor();

        return outputTensor.getDataAsFloatArray();
    }

    public float verify(float[] speaker1, float[] speaker2) {
        float dot = 0f, normA = 0f, normB = 0f;

        for (int i = 0; i < speaker1.length; i++) {
            dot += speaker1[i] * speaker2[i];
            normA += speaker1[i] * speaker1[i];
            normB += speaker2[i] * speaker2[i];
        }

        float denom = (float) (Math.sqrt(normA) * Math.sqrt(normB));
        if (denom == 0f) return 0f;

        return dot / denom;
    }

    public void stopRecording() {
        if(recorder != null) {
            recorder.release();
        }
    }

}
