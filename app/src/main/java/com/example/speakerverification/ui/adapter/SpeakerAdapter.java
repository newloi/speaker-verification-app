package com.example.speakerverification.ui.adapter;

import android.annotation.SuppressLint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.widget.PopupMenu;
import androidx.recyclerview.widget.RecyclerView;

import com.example.speakerverification.R;
import com.example.speakerverification.dto.response.SpeakerResponse;

import java.util.ArrayList;
import java.util.List;

public class SpeakerAdapter extends RecyclerView.Adapter<SpeakerAdapter.SpeakerViewHolder> {

    private List<SpeakerResponse> speakers = new ArrayList<>();
    private final OnItemMenuClickListener onItemMenuClickListener;

    public interface OnItemMenuClickListener {
        void onUpdateClick(SpeakerResponse speaker);
        void onDeleteClick(SpeakerResponse speaker);
    }

    public SpeakerAdapter(OnItemMenuClickListener listener) {
        this.onItemMenuClickListener = listener;
    }

    @NonNull
    @Override
    public SpeakerViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_speaker, parent, false);
        return new SpeakerViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull SpeakerViewHolder holder, int position) {
        SpeakerResponse currentSpeaker = speakers.get(position);
        holder.bind(currentSpeaker, onItemMenuClickListener);
    }

    @Override
    public int getItemCount() {
        return speakers.size();
    }

    @SuppressLint("NotifyDataSetChanged")
    public void setSpeakers(List<SpeakerResponse> speakers) {
        this.speakers = speakers;
        notifyDataSetChanged();
    }

    static class SpeakerViewHolder extends RecyclerView.ViewHolder {
        private final TextView nameTextView;
        private final TextView idTextView;
        private final ImageButton menuButton;

        public SpeakerViewHolder(@NonNull View itemView) {
            super(itemView);
            nameTextView = itemView.findViewById(R.id.speaker_name_text);
            idTextView = itemView.findViewById(R.id.speaker_id_text);
            menuButton = itemView.findViewById(R.id.menu_button);
        }

        public void bind(final SpeakerResponse speaker, final OnItemMenuClickListener listener) {
            nameTextView.setText(speaker.getFullName());
            idTextView.setText("MSSV: " + speaker.getStudentId());

            menuButton.setOnClickListener(view -> {
                PopupMenu popup = new PopupMenu(view.getContext(), view);
                popup.inflate(R.menu.speaker_item_menu);

                popup.setOnMenuItemClickListener(item -> {
                    int itemId = item.getItemId();
                    if (itemId == R.id.action_update_speaker) {
                        listener.onUpdateClick(speaker);
                        return true;
                    } else if (itemId == R.id.action_delete_speaker) {
                        listener.onDeleteClick(speaker);
                        return true;
                    }
                    return false;
                });

                popup.show();
            });
        }
    }
}
