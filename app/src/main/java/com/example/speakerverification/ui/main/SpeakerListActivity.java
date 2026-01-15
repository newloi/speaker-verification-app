package com.example.speakerverification.ui.main;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.widget.SearchView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.example.speakerverification.R;
import com.example.speakerverification.databinding.ActivitySpeakerListBinding;
import com.example.speakerverification.dto.response.SpeakerResponse;
import com.example.speakerverification.ui.adapter.SpeakerAdapter;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import dagger.hilt.android.AndroidEntryPoint;
import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;

@AndroidEntryPoint
@FieldDefaults(level = AccessLevel.PRIVATE)
public class SpeakerListActivity extends AppCompatActivity {
    SpeakerListViewModel viewModel;
    ActivitySpeakerListBinding binding;
    SpeakerAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySpeakerListBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        binding.toolbar.setNavigationOnClickListener(v -> finish());

        setupRecyclerView();

        viewModel = new ViewModelProvider(this).get(SpeakerListViewModel.class);

        viewModel.allSpeakers.observe(this, speakers -> {
            if (speakers == null || speakers.isEmpty()) {
                binding.emptyListText.setVisibility(View.VISIBLE);
                binding.speakersRecyclerView.setVisibility(View.GONE);
            } else {
                binding.emptyListText.setVisibility(View.GONE);
                binding.speakersRecyclerView.setVisibility(View.VISIBLE);
                adapter.setSpeakers(speakers);
            }
        });

        viewModel.isLoading.observe(this, isLoading -> {
            if(isLoading) binding.loadingOverlay.setVisibility(View.VISIBLE);
            else binding.loadingOverlay.setVisibility(View.GONE);
        });

        viewModel.deleteSuccess.observe(this, deleteSuccess -> {
            if(deleteSuccess) {
                Toast.makeText(this, R.string.delete_success, Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, R.string.delete_fail, Toast.LENGTH_SHORT).show();
            }
        });

        viewModel.messageError.observe(this, message -> {
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
        });
    }

    private void setupRecyclerView() {
        adapter = new SpeakerAdapter(new SpeakerAdapter.OnItemMenuClickListener() {
            @Override
            public void onUpdateClick(SpeakerResponse speaker) {
                Intent intent = new Intent(SpeakerListActivity.this, RegisterActivity.class);
                intent.putExtra("SPEAKER_ID", speaker.getId());
                intent.putExtra("SPEAKER_FULL_NAME", speaker.getFullName());
                intent.putExtra("SPEAKER_STUDENT_ID", speaker.getStudentId());
                intent.putExtra("SPEAKER_VOICE_EMBEDDING", speaker.getVoiceEmbedding());
                startActivity(intent);
            }

            @Override
            public void onDeleteClick(SpeakerResponse speaker) {
                showDeleteConfirmationDialog(speaker);
            }

        });

        binding.speakersRecyclerView.setAdapter(adapter);
    }

    private void showDeleteConfirmationDialog(SpeakerResponse speaker) {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Xác nhận xóa")
                .setMessage("Bạn có chắc chắn muốn xóa hồ sơ của '" + speaker.getFullName() + "' không? Hành động này không thể hoàn tác.")
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Xóa", (dialog, which) -> {
                    viewModel.delete(speaker.getId());
                })
                .show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        viewModel.loadAllSpeakers();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.speaker_list_menu, menu);

        MenuItem searchItem = menu.findItem(R.id.action_search);
        SearchView searchView = (SearchView) searchItem.getActionView();
        setupSearchView(searchView);
        return true;
    }

    private void setupSearchView(SearchView searchView) {
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                viewModel.searchSpeakers(query);
                searchView.clearFocus();
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newtext) {
                viewModel.searchSpeakers(newtext);
                return true;
            }
        });
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if(item.getItemId() == R.id.action_refresh) {
            viewModel.loadAllSpeakers();
            return true;
        } else {
            return super.onOptionsItemSelected(item);
        }
    }
}
