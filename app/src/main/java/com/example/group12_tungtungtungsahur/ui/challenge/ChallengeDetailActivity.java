package com.example.group12_tungtungtungsahur.ui.challenge;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import com.airbnb.lottie.LottieAnimationView;
import com.example.group12_tungtungtungsahur.Badge;
import com.example.group12_tungtungtungsahur.Challenge;
import com.example.group12_tungtungtungsahur.R;
import com.example.group12_tungtungtungsahur.data.ChallengeRepository;
import com.google.firebase.Timestamp;

public class ChallengeDetailActivity extends AppCompatActivity {
    private static final String TAG = "ChallengeDetailActivity";
    private static final String EXTRA_ID = "c_id";
    private static final String EXTRA_NAME = "c_name";
    private static final String EXTRA_DESC = "c_desc";
    private static final String EXTRA_GOAL = "c_goal";
    private static final String EXTRA_PROGRESS = "c_progress";

    private ChallengeRepository repo;
    private Challenge c;
    private ProgressBar progress;
    private TextView tvPct;
    private LottieAnimationView celebrationAnimation;

    public static void start(Context ctx, Challenge c) {
        try {
            if (ctx == null) {
                android.util.Log.e("ChallengeDetailActivity", "Context is null");
                return;
            }
            if (c == null) {
                android.util.Log.e("ChallengeDetailActivity", "Challenge is null");
                android.widget.Toast.makeText(ctx, "Error: Challenge data is missing", android.widget.Toast.LENGTH_SHORT).show();
                return;
            }
            
            Intent i = new Intent(ctx, ChallengeDetailActivity.class);
            i.putExtra(EXTRA_ID, c.getId() != null ? c.getId() : "");
            i.putExtra(EXTRA_NAME, c.getName() != null ? c.getName() : "Challenge");
            i.putExtra(EXTRA_DESC, c.getDescription() != null ? c.getDescription() : "No description available");
            i.putExtra(EXTRA_GOAL, c.getGoalCount());
            i.putExtra(EXTRA_PROGRESS, c.getProgressCount());
            ctx.startActivity(i);
        } catch (Exception e) {
            android.util.Log.e("ChallengeDetailActivity", "Error starting ChallengeDetailActivity", e);
            if (ctx != null) {
                android.widget.Toast.makeText(ctx, "Failed to open challenge: " + e.getMessage(), android.widget.Toast.LENGTH_LONG).show();
            }
        }
    }

    @Override protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        try {
            setContentView(R.layout.activity_challenge_detail);
            Log.d(TAG, "Layout set successfully");

            try {
                repo = new ChallengeRepository();
                Log.d(TAG, "Repository created successfully");
            } catch (Exception e) {
                Log.e(TAG, "Failed to create repository", e);
                // Continue with null repo - will work in offline mode
            }

            c = new Challenge();
            c.setId(getIntent().getStringExtra(EXTRA_ID));
            c.setName(getIntent().getStringExtra(EXTRA_NAME));
            c.setDescription(getIntent().getStringExtra(EXTRA_DESC));
            c.setGoalCount(getIntent().getIntExtra(EXTRA_GOAL, 7));
            c.setProgressCount(getIntent().getIntExtra(EXTRA_PROGRESS, 0));

            TextView title = findViewById(R.id.tvTitle);
            TextView desc  = findViewById(R.id.tvDesc);
            progress = findViewById(R.id.progress);
            tvPct    = findViewById(R.id.tvPct);
            Button btnCheckin = findViewById(R.id.btnCheckin);
            celebrationAnimation = findViewById(R.id.celebrationAnimation);

            if (title != null) title.setText(c.getName() != null ? c.getName() : "Challenge");
            if (desc != null) desc.setText(c.getDescription() != null ? c.getDescription() : "No description available");
            
            updateUI();

            if (btnCheckin != null) {
                btnCheckin.setOnClickListener(v -> handleCheckIn());
                updateCheckInButtonState(btnCheckin);
            }
            
            Log.d(TAG, "ChallengeDetailActivity initialized successfully");
        } catch (Exception e) {
            Log.e(TAG, "Error in onCreate", e);
            // Create a simple fallback layout
            TextView fallbackView = new TextView(this);
            fallbackView.setText("Challenge Detail - Error occurred: " + e.getMessage());
            fallbackView.setTextSize(16);
            fallbackView.setPadding(20, 20, 20, 20);
            setContentView(fallbackView);
        }
    }

    private void handleCheckIn() {
        Log.d(TAG, "handleCheckIn called for: " + c.getName());
        try {
            // Check if challenge is already completed
            if (c.isCompleted()) {
                android.widget.Toast.makeText(this, "This challenge is already completed! 🎉", android.widget.Toast.LENGTH_SHORT).show();
                return;
            }
            
            // Get current date to track daily check-ins
            java.text.SimpleDateFormat dateFormat = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault());
            String today = dateFormat.format(new java.util.Date());
            
            // Check if user already checked in today
            String checkInKey = "checkin_" + c.getId() + "_" + today;
            android.content.SharedPreferences prefs = getSharedPreferences("challenge_checkins", MODE_PRIVATE);
            
            if (prefs.getBoolean(checkInKey, false)) {
                android.widget.Toast.makeText(this, "You've already checked in today! Come back tomorrow. 😊", android.widget.Toast.LENGTH_SHORT).show();
                return;
            }
            
            if (repo == null) {
                Log.d(TAG, "Repository is null, updating locally");
                // Update challenge locally
                c.setProgressCount(c.getProgressCount() + 1);
                
                // Mark today as checked in
                prefs.edit().putBoolean(checkInKey, true).apply();
                
                // Update UI
                updateUI();
                updateCheckInButtonState(findViewById(R.id.btnCheckin));
                
                // Check if challenge is completed
                if (c.getProgressCount() >= c.getGoalCount() && !c.isCompleted()) {
                    c.setCompleted(true);
                    showCelebrationAnimation();
                    android.widget.Toast.makeText(this, "🎉 Challenge completed: " + c.getName(), android.widget.Toast.LENGTH_LONG).show();
                } else {
                    android.widget.Toast.makeText(this, "✅ Daily check-in successful! Progress: " + c.getProgressCount() + "/" + c.getGoalCount(), android.widget.Toast.LENGTH_SHORT).show();
                }
                return;
            }
            
            // Update progress in Firebase
            repo.incrementProgress(c.getId(), 1).addOnSuccessListener(a -> {
                Log.d(TAG, "Check-in successful in Firebase");
                c.setProgressCount(c.getProgressCount() + 1);
                
                // Mark today as checked in
                prefs.edit().putBoolean(checkInKey, true).apply();
                
                // Update UI
                updateUI();
                updateCheckInButtonState(findViewById(R.id.btnCheckin));
                
                // Check if challenge is completed
                if (c.getProgressCount() >= c.getGoalCount() && !c.isCompleted()) {
                    c.setCompleted(true);
                    Badge badge = new Badge(null,
                            "Completed " + c.getName(),
                            "https://i.imgur.com/8w0.png",
                            "You finished this challenge!");
                    badge.setUnlockedAt(Timestamp.now());
                    repo.markCompletedAndAward(c.getId(), badge);
                    
                    showCelebrationAnimation();
                    android.widget.Toast.makeText(this, "🎉 Challenge completed: " + c.getName(), android.widget.Toast.LENGTH_LONG).show();
                } else {
                    android.widget.Toast.makeText(this, "✅ Daily check-in successful! Progress: " + c.getProgressCount() + "/" + c.getGoalCount(), android.widget.Toast.LENGTH_SHORT).show();
                }
            }).addOnFailureListener(e -> {
                Log.e(TAG, "Failed to check-in in Firebase", e);
                // Still update locally as fallback
                c.setProgressCount(c.getProgressCount() + 1);
                prefs.edit().putBoolean(checkInKey, true).apply();
                updateUI();
                updateCheckInButtonState(findViewById(R.id.btnCheckin));
                android.widget.Toast.makeText(this, "✅ Daily check-in successful (offline mode)!", android.widget.Toast.LENGTH_SHORT).show();
            });
        } catch (Exception e) {
            Log.e(TAG, "Error in handleCheckIn", e);
            android.widget.Toast.makeText(this, "Error checking in: " + e.getMessage(), android.widget.Toast.LENGTH_LONG).show();
        }
    }

    private void showCelebrationAnimation() {
        try {
            if (celebrationAnimation != null) {
                Log.d(TAG, "Showing celebration animation");
                celebrationAnimation.setVisibility(android.view.View.VISIBLE);
                
                try {
                    celebrationAnimation.playAnimation();
                } catch (Exception animError) {
                    Log.e(TAG, "Failed to play Lottie animation", animError);
                    // Animation failed, but we can still show the view
                }
                
                // Hide animation after it completes
                celebrationAnimation.postDelayed(() -> {
                    if (celebrationAnimation != null) {
                        celebrationAnimation.setVisibility(android.view.View.GONE);
                    }
                }, 3000); // 3 seconds
            } else {
                Log.w(TAG, "Celebration animation view is null");
                // Show a simple toast instead
                android.widget.Toast.makeText(this, "🎉 Challenge completed!", android.widget.Toast.LENGTH_LONG).show();
            }
        } catch (Exception e) {
            Log.e(TAG, "Error in showCelebrationAnimation", e);
            // Show a simple toast as fallback
            android.widget.Toast.makeText(this, "🎉 Challenge completed!", android.widget.Toast.LENGTH_LONG).show();
        }
    }

    private void updateUI() {
        try {
            int pct = (int) Math.min(100,
                    Math.round((c.getProgressCount() * 100f) / Math.max(1, c.getGoalCount())));
            
            if (progress != null) {
                progress.setProgress(pct);
            }
            
            if (tvPct != null) {
                tvPct.setText(pct + "% complete");
            }
            
            Log.d(TAG, "UI updated - Progress: " + pct + "%");
        } catch (Exception e) {
            Log.e(TAG, "Error in updateUI", e);
        }
    }
    
    private void updateCheckInButtonState(Button btnCheckin) {
        try {
            if (btnCheckin == null || c == null) return;
            
            if (c.isCompleted()) {
                btnCheckin.setText("🎉 Challenge Completed");
                btnCheckin.setEnabled(false);
                btnCheckin.setBackgroundColor(android.graphics.Color.parseColor("#4CAF50")); // Green
            } else {
                // Check if user already checked in today
                java.text.SimpleDateFormat dateFormat = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault());
                String today = dateFormat.format(new java.util.Date());
                String checkInKey = "checkin_" + c.getId() + "_" + today;
                android.content.SharedPreferences prefs = getSharedPreferences("challenge_checkins", MODE_PRIVATE);
                
                if (prefs.getBoolean(checkInKey, false)) {
                    btnCheckin.setText("✅ Checked in today");
                    btnCheckin.setEnabled(false);
                    btnCheckin.setBackgroundColor(android.graphics.Color.parseColor("#4CAF50")); // Green
                } else {
                    btnCheckin.setText("✅ Check-in Today");
                    btnCheckin.setEnabled(true);
                    btnCheckin.setBackgroundColor(android.graphics.Color.parseColor("#2196F3")); // Blue
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Error in updateCheckInButtonState", e);
        }
    }
}
