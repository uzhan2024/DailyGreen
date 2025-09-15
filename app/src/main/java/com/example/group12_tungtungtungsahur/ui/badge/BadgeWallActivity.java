package com.example.group12_tungtungtungsahur.ui.badge;

import android.os.Bundle;
import android.util.Log;
import android.widget.TextView;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.group12_tungtungtungsahur.Badge;
import com.example.group12_tungtungtungsahur.R;
import com.example.group12_tungtungtungsahur.data.ChallengeRepository;
import com.example.group12_tungtungtungsahur.data.MockDataProvider;
import com.google.firebase.firestore.*;
import java.util.ArrayList;
import java.util.List;

public class BadgeWallActivity extends AppCompatActivity {
    private static final String TAG = "BadgeWallActivity";
    private ChallengeRepository repo;
    private BadgeAdapter adapter;
    private ListenerRegistration reg;

    @Override protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(TAG, "onCreate called");
        
        try {
            setContentView(R.layout.activity_badge_wall);
            Log.d(TAG, "Layout set successfully");

            // Layout is working if we reach this point
            Log.d(TAG, "Layout loaded successfully");

            repo = new ChallengeRepository();
            Log.d(TAG, "Repository created");
            
            RecyclerView rv = findViewById(R.id.rvBadges);
            if (rv != null) {
                Log.d(TAG, "RecyclerView found");
                
                rv.setLayoutManager(new GridLayoutManager(this, 2)); // 2 columns grid
                Log.d(TAG, "GridLayoutManager set");
                
                adapter = new BadgeAdapter(this::handleViewDetails);
                Log.d(TAG, "Adapter created");
                
                rv.setAdapter(adapter);
                Log.d(TAG, "Adapter set");
            } else {
                Log.e(TAG, "RecyclerView not found!");
            }
            
            Log.d(TAG, "onCreate completed successfully");
            
        } catch (Exception e) {
            Log.e(TAG, "Error in onCreate", e);
            // Create a simple fallback layout
            TextView fallbackView = new TextView(this);
            fallbackView.setText("BadgeWallActivity - Error occurred: " + e.getMessage());
            fallbackView.setTextSize(16);
            fallbackView.setPadding(20, 20, 20, 20);
            setContentView(fallbackView);
        }
    }

    @Override protected void onStart() {
        super.onStart();
        Log.d(TAG, "onStart called");
        
        try {
            reg = repo.listenBadges((snap, e) -> {
                if (e != null) {
                    Log.e(TAG, "Firebase error", e);
                    return;
                }
                if (snap == null) {
                    Log.d(TAG, "Firebase snapshot is null");
                    return;
                }
                
                List<Badge> list = new ArrayList<>();
                for (DocumentSnapshot d : snap.getDocuments()) {
                    Badge b = d.toObject(Badge.class);
                    if (b != null) { 
                        b.setId(d.getId()); 
                        list.add(b); 
                    }
                }
                Log.d(TAG, "Loaded " + list.size() + " badges from Firebase");
                if (adapter != null) {
                    adapter.submit(list);
                }
            });
            
            // If Firebase is not available, show empty list
            if (reg == null) {
                Log.d(TAG, "Firebase not available, loading mock data");
                // Load mock data for testing
                if (adapter != null) {
                    adapter.submit(MockDataProvider.getMockBadges());
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Error in onStart", e);
            // Load mock data as fallback
            if (adapter != null) {
                adapter.submit(MockDataProvider.getMockBadges());
            }
        }
    }

    @Override protected void onStop() {
        super.onStop();
        Log.d(TAG, "onStop called");
        if (reg != null) {
            reg.remove();
            Log.d(TAG, "Firebase listener removed");
        }
    }
    
    /**
     * Handles badge details view
     */
    private void handleViewDetails(Badge badge) {
        if (badge == null) {
            Log.e(TAG, "Badge is null, cannot show details");
            android.widget.Toast.makeText(this, "Error: Badge data is invalid", android.widget.Toast.LENGTH_SHORT).show();
            return;
        }
        
        Log.d(TAG, "Showing details for badge: " + badge.getName());
        showBadgeDetailsDialog(badge);
    }
    
    /**
     * Shows a dialog with detailed badge information
     */
    private void showBadgeDetailsDialog(Badge badge) {
        // Create a custom dialog layout
        android.view.LayoutInflater inflater = getLayoutInflater();
        android.view.View dialogView = inflater.inflate(R.layout.dialog_badge_details, null);
        
        // Get views from dialog
        android.widget.ImageView ivBadge = dialogView.findViewById(R.id.ivBadgeDetails);
        android.widget.TextView tvBadgeName = dialogView.findViewById(R.id.tvBadgeNameDetails);
        android.widget.TextView tvBadgeDesc = dialogView.findViewById(R.id.tvBadgeDescDetails);
        android.widget.TextView tvUnlockedDate = dialogView.findViewById(R.id.tvUnlockedDate);
        
        // Set badge information
        tvBadgeName.setText(badge.getName());
        tvBadgeDesc.setText(badge.getDescription());
        
        // Format unlocked date
        if (badge.getUnlockedAt() != null) {
            java.text.SimpleDateFormat dateFormat = new java.text.SimpleDateFormat("MMM dd, yyyy 'at' HH:mm", java.util.Locale.getDefault());
            String formattedDate = dateFormat.format(badge.getUnlockedAt().toDate());
            tvUnlockedDate.setText("Unlocked on " + formattedDate);
        } else {
            tvUnlockedDate.setText("Unlocked recently");
        }
        
        // Load badge image
        if (badge.getImageUrl() != null && !badge.getImageUrl().isEmpty()) {
            com.bumptech.glide.Glide.with(this)
                    .load(badge.getImageUrl())
                    .placeholder(R.drawable.ic_launcher_foreground)
                    .error(R.drawable.ic_launcher_foreground)
                    .into(ivBadge);
        } else {
            ivBadge.setImageResource(R.drawable.ic_launcher_foreground);
        }
        
        // Create and show dialog
        androidx.appcompat.app.AlertDialog.Builder builder = new androidx.appcompat.app.AlertDialog.Builder(this);
        builder.setTitle("Badge Details")
               .setView(dialogView)
               .setPositiveButton("Close", (dialog, which) -> {
                   Log.d(TAG, "Badge details dialog closed");
               })
               .show();
    }
}
