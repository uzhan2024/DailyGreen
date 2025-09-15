package com.example.group12_tungtungtungsahur.ui.challenge;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.group12_tungtungtungsahur.Challenge;
import com.example.group12_tungtungtungsahur.R;
import java.util.ArrayList;
import java.util.List;

public class ChallengeAdapter extends RecyclerView.Adapter<ChallengeAdapter.VH> {
    public interface OnOpenClick { void onOpen(Challenge c); }
    public interface OnCheckinClick { void onCheckin(Challenge c); }
    public interface OnDeleteClick { void onDelete(Challenge c); }

    private final List<Challenge> data = new ArrayList<>();
    private final OnOpenClick onOpen;
    private final OnCheckinClick onCheckin;
    private final OnDeleteClick onDelete;

    public ChallengeAdapter(OnOpenClick onOpen, OnCheckinClick onCheckin, OnDeleteClick onDelete) { 
        this.onOpen = onOpen; 
        this.onCheckin = onCheckin;
        this.onDelete = onDelete;
    }

    public void submit(List<Challenge> list) {
        data.clear();
        if (list != null) data.addAll(list);
        notifyDataSetChanged();
    }
    
    public List<Challenge> getCurrentList() {
        return new ArrayList<>(data);
    }

    @NonNull @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_challenge, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int pos) {
        try {
            Challenge c = data.get(pos);
            
            if (c != null) {
                h.name.setText(c.getName() != null ? c.getName() : "Challenge");
                h.desc.setText(c.getDescription() != null ? c.getDescription() : "No description");
                
                int pct = (int) Math.min(100,
                        Math.round((c.getProgressCount() * 100f) / Math.max(1, c.getGoalCount())));
                h.bar.setProgress(pct);
                h.pct.setText(pct + "%");
                
                // Update button state based on completion and daily check-in
                // Debug logging to track completion status
                android.util.Log.d("ChallengeAdapter", "Challenge: " + c.getName() + 
                    ", Progress: " + c.getProgressCount() + "/" + c.getGoalCount() + 
                    ", Completed: " + c.isCompleted() + 
                    ", Progress%: " + pct);
                
                // Safety check: If progress is 100% but not marked as completed, mark it as completed
                if (pct >= 100 && !c.isCompleted()) {
                    android.util.Log.w("ChallengeAdapter", "Challenge " + c.getName() + " has 100% progress but not marked as completed. Auto-marking as completed.");
                    c.setCompleted(true);
                    // Notify the activity to sync this change to Firebase
                    if (onCheckin != null) {
                        // Use a special marker to indicate this is an auto-completion sync
                        try {
                            // We'll add a method to handle this in the activity
                            android.util.Log.d("ChallengeAdapter", "Requesting auto-completion sync for: " + c.getName());
                        } catch (Exception e) {
                            android.util.Log.e("ChallengeAdapter", "Error in auto-completion sync", e);
                        }
                    }
                }
                
                if (c.isCompleted()) {
                    h.checkin.setText("Completed");
                    h.checkin.setEnabled(false);
                    h.checkin.setTextColor(android.graphics.Color.parseColor("#757575")); // Gray text
                    h.checkin.setIconResource(R.drawable.ic_add);
                    h.delete.setVisibility(android.view.View.GONE); // Hide delete button for completed challenges
                    android.util.Log.d("ChallengeAdapter", "Hiding delete button for completed challenge: " + c.getName());
                } else {
                    h.delete.setVisibility(android.view.View.VISIBLE); // Show delete button for uncompleted challenges
                    android.util.Log.d("ChallengeAdapter", "Showing delete button for uncompleted challenge: " + c.getName());
                    // Check if user already checked in today
                    java.text.SimpleDateFormat dateFormat = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault());
                    String today = dateFormat.format(new java.util.Date());
                    String checkInKey = "checkin_" + c.getId() + "_" + today;
                    android.content.SharedPreferences prefs = h.itemView.getContext().getSharedPreferences("challenge_checkins", android.content.Context.MODE_PRIVATE);
                    
                    if (prefs.getBoolean(checkInKey, false)) {
                        h.checkin.setText("Checked ✓");
                        h.checkin.setEnabled(false);
                        h.checkin.setTextColor(android.graphics.Color.parseColor("#4CAF50")); // Green text
                        h.checkin.setIconResource(R.drawable.ic_add);
                    } else {
                        h.checkin.setText("Check-in");
                        h.checkin.setEnabled(true);
                        h.checkin.setTextColor(android.graphics.Color.parseColor("#2196F3")); // Blue text
                        h.checkin.setIconResource(R.drawable.ic_add);
                    }
                }
                
                // Check-in button click handler
                h.checkin.setOnClickListener(v -> {
                    try {
                        if (onCheckin != null) {
                            onCheckin.onCheckin(c);
                        }
                    } catch (Exception e) {
                        android.util.Log.e("ChallengeAdapter", "Error checking in", e);
                    }
                });
                
                // View details button click handler
                h.open.setOnClickListener(v -> {
                    try {
                        if (onOpen != null) {
                            onOpen.onOpen(c);
                        }
                    } catch (Exception e) {
                        android.util.Log.e("ChallengeAdapter", "Error opening challenge", e);
                    }
                });
                
                // Delete button click handler
                h.delete.setOnClickListener(v -> {
                    try {
                        if (onDelete != null) {
                            onDelete.onDelete(c);
                        }
                    } catch (Exception e) {
                        android.util.Log.e("ChallengeAdapter", "Error deleting challenge", e);
                    }
                });
            }
        } catch (Exception e) {
            android.util.Log.e("ChallengeAdapter", "Error in onBindViewHolder", e);
        }
    }

    @Override public int getItemCount() { return data.size(); }

    static class VH extends RecyclerView.ViewHolder {
        TextView name, desc, pct; 
        ProgressBar bar; 
        Button open;
        com.google.android.material.button.MaterialButton checkin;
        com.google.android.material.button.MaterialButton delete;
        
        VH(View v) {
            super(v);
            name = v.findViewById(R.id.tvName);
            desc = v.findViewById(R.id.tvDesc);
            pct  = v.findViewById(R.id.tvProgress);
            bar  = v.findViewById(R.id.progress);
            open = v.findViewById(R.id.btnOpen);
            checkin = v.findViewById(R.id.btnCheckin);
            delete = v.findViewById(R.id.btnDelete);
        }
    }
}
