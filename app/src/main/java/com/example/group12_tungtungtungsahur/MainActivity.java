package com.example.group12_tungtungtungsahur;

import android.content.Intent;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.FragmentContainerView;   // <-- added
import androidx.fragment.app.FragmentManager;        // <-- added
import androidx.fragment.app.FragmentTransaction;    // <-- added

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.target.CustomTarget;
import com.bumptech.glide.request.transition.Transition;
import com.example.group12_tungtungtungsahur.ui.badge.BadgeWallActivity;
import com.example.group12_tungtungtungsahur.ui.challenge.ChallengesListActivity;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

import javax.net.ssl.HttpsURLConnection;

public class MainActivity extends AppCompatActivity {
    private static final String TAG = "MainActivity";
    
    private MaterialToolbar toolbar;
    private FirebaseFirestore db;

    // profile image selector
    private final ActivityResultLauncher<String> avatarPicker =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) uploadAvatarToImgBB(uri);
            });

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Initialize Firebase and toolbar
        db = FirebaseFirestore.getInstance();
        toolbar = findViewById(R.id.toolbar);
        
        // Set up toolbar navigation click listener
        toolbar.setNavigationOnClickListener(v -> showProfileSheet());
        setToolbarAvatar(null);
        loadUserProfileAndBind();

        // === NEW: load DashboardFragment into the container if present ===
        FragmentContainerView container = findViewById(R.id.fragment_container);
        if (container != null && savedInstanceState == null) {
            try {
                FragmentManager fm = getSupportFragmentManager();
                FragmentTransaction tx = fm.beginTransaction();
                tx.replace(
                        R.id.fragment_container,
                        new com.example.group12_tungtungtungsahur.ui.dashboard.DashboardFragment()
                );
                tx.commit();
                Log.d(TAG, "DashboardFragment loaded into fragment_container");
            } catch (Exception e) {
                Log.e(TAG, "Failed to load DashboardFragment", e);
            }
        }
        // === END NEW ===

        // Load and update statistics
        loadStatistics();

        // Find buttons and cards
        MaterialButton btnChallenges = findViewById(R.id.button);
        MaterialCardView btnBadges = findViewById(R.id.btnBadges);
        MaterialCardView btnHabits = findViewById(R.id.btnHabits);
        MaterialCardView btnDailyTips = findViewById(R.id.btnDailyTips);

        // Add click listeners with debugging
        btnChallenges.setOnClickListener(v -> {
            Log.d(TAG, "Challenges button clicked");
            Toast.makeText(this, "Challenges button clicked!", Toast.LENGTH_SHORT).show();
            // Navigate to ChallengesListActivity
            try {
                Log.d(TAG, "Creating intent for ChallengesListActivity");
                Intent intent = new Intent(this, ChallengesListActivity.class);
                Log.d(TAG, "Intent created, starting activity");
                startActivity(intent);
                Log.d(TAG, "Successfully started ChallengesListActivity");
            } catch (Exception e) {
                Log.e(TAG, "Failed to start ChallengesListActivity", e);
                Toast.makeText(this, "Failed to open Challenges: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        });

        btnBadges.setOnClickListener(v -> {
            Log.d(TAG, "Badges button clicked");
            Toast.makeText(this, "Badges button clicked!", Toast.LENGTH_SHORT).show();
            // Navigate to BadgeWallActivity
            try {
                Log.d(TAG, "Creating intent for BadgeWallActivity");
                Intent intent = new Intent(this, BadgeWallActivity.class);
                Log.d(TAG, "Intent created, starting activity");
                startActivity(intent);
                Log.d(TAG, "Successfully started BadgeWallActivity");
            } catch (Exception e) {
                Log.e(TAG, "Failed to start BadgeWallActivity", e);
                Toast.makeText(this, "Failed to open Badges: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        });

        // Habit Tracker button
        btnHabits.setOnClickListener(v -> {
            Log.d(TAG, "Habits button clicked");
            Toast.makeText(this, "Habits button clicked!", Toast.LENGTH_SHORT).show();
            try {
                Log.d(TAG, "Creating intent for HabitsActivity");
                Intent intent = new Intent(this, com.example.group12_tungtungtungsahur.habit.HabitsActivity.class);
                Log.d(TAG, "Intent created, starting activity");
                startActivity(intent);
                Log.d(TAG, "Successfully started HabitsActivity");
            } catch (Exception e) {
                Log.e(TAG, "Failed to start HabitsActivity", e);
                Toast.makeText(this, "Failed to open Habits: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        });

        // Daily Tips button
        btnDailyTips.setOnClickListener(v -> {
            Log.d(TAG, "Daily Tips button clicked");
            Toast.makeText(this, "Daily Tips button clicked!", Toast.LENGTH_SHORT).show();
            try {
                Log.d(TAG, "Creating intent for DailyTipActivity");
                Intent intent = new Intent(this, com.example.group12_tungtungtungsahur.tips.DailyTipActivity.class);
                Log.d(TAG, "Intent created, starting activity");
                startActivity(intent);
                Log.d(TAG, "Successfully started DailyTipActivity");
            } catch (Exception e) {
                Log.e(TAG, "Failed to start DailyTipActivity", e);
                Toast.makeText(this, "Failed to open Daily Tips: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        });

        // Community button click listener
        MaterialCardView btnCommunity = findViewById(R.id.btnCommunity);
        btnCommunity.setOnClickListener(v -> {
            Log.d(TAG, "Community button clicked");
            Toast.makeText(this, "Community clicked!", Toast.LENGTH_SHORT).show();
            // Navigate to FeedActivity (Community Board)
            try {
                Log.d(TAG, "Creating intent for FeedActivity from Community");
                Intent intent = new Intent(this, com.example.group12_tungtungtungsahur.community.FeedActivity.class);
                Log.d(TAG, "Intent created, starting activity");
                startActivity(intent);
                Log.d(TAG, "Successfully started FeedActivity from Community");
            } catch (Exception e) {
                Log.e(TAG, "Failed to start FeedActivity from Community", e);
                Toast.makeText(this, "Failed to open Community: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void signInThenOpen() {
        Log.d(TAG, "signInThenOpen called");
        try {
            FirebaseAuth.getInstance().signInAnonymously()
                    .addOnSuccessListener(r -> {
                        Log.d(TAG, "Firebase auth success for challenges");
                        startActivity(new Intent(this, ChallengesListActivity.class));
                    })
                    .addOnFailureListener(e -> {
                        Log.e(TAG, "Firebase auth failed for challenges", e);
                        startActivity(new Intent(this, ChallengesListActivity.class));
                    });
        } catch (Exception e) {
            Log.e(TAG, "Exception in signInThenOpen", e);
            startActivity(new Intent(this, ChallengesListActivity.class));
        }
    }

    // ========= Profile Menu Methods =========
    private void loadUserProfileAndBind() {
        FirebaseUser u = FirebaseAuth.getInstance().getCurrentUser();
        if (u == null) {
            setToolbarAvatar(null);
            return;
        }
        DocumentReference me = db.collection("users").document(u.getUid());
        me.addSnapshotListener((snap, e) -> {
            if (snap == null || !snap.exists()) return;
            String avatar = snap.getString("avatarUrl");
            setToolbarAvatar(avatar);
        });
    }

    private void setToolbarAvatar(@Nullable String url) {
        if (url == null || url.isEmpty()) {
            toolbar.setNavigationIcon(R.drawable.ic_person_24);
            return;
        }

        int size = (int) (48 * getResources().getDisplayMetrics().density);

        Glide.with(this)
                .asDrawable()
                .load(url)
                .circleCrop()
                .into(new CustomTarget<Drawable>(size, size) {
                    @Override
                    public void onResourceReady(Drawable resource, Transition<? super Drawable> transition) {
                        toolbar.setNavigationIcon(resource);
                    }
                    @Override
                    public void onLoadCleared(@Nullable Drawable placeholder) {}
                });
    }

    private void showProfileSheet() {
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        View sheet = getLayoutInflater().inflate(R.layout.sheet_profile_menu, null, false);
        dialog.setContentView(sheet);

        ImageView img = sheet.findViewById(R.id.imgAvatarLarge);
        TextView tvName = sheet.findViewById(R.id.tvDisplayName);
        TextView tvEmail = sheet.findViewById(R.id.tvEmail);

        FirebaseUser u = FirebaseAuth.getInstance().getCurrentUser();
        if (u != null) {
            tvName.setText(u.getDisplayName() == null ? "User" : u.getDisplayName());
            tvEmail.setText(u.getEmail());
            db.collection("users").document(u.getUid()).get()
                    .addOnSuccessListener(d -> {
                        String url = d.getString("avatarUrl");
                        Glide.with(this).load(url)
                                .circleCrop()
                                .placeholder(R.drawable.ic_person_24)
                                .into(img);
                    });
        }

        sheet.findViewById(R.id.btnChangeAvatar).setOnClickListener(v -> {
            dialog.dismiss();
            pickAvatarImage();
        });

        // Navigation buttons
        sheet.findViewById(R.id.btnGotoA).setOnClickListener(v -> {
            dialog.dismiss();
            startActivity(new Intent(this, com.example.group12_tungtungtungsahur.tips.DailyTipActivity.class));
        });
        sheet.findViewById(R.id.btnGotoB).setOnClickListener(v -> {
            dialog.dismiss();
            startActivity(new Intent(this, ChallengesListActivity.class));
        });
        sheet.findViewById(R.id.btnGotoC).setOnClickListener(v -> {
            dialog.dismiss();
            startActivity(new Intent(this, com.example.group12_tungtungtungsahur.community.FeedActivity.class));
        });
        sheet.findViewById(R.id.btnGotoD).setOnClickListener(v -> {
            dialog.dismiss();
            // Already on dashboard, just dismiss
        });
        sheet.findViewById(R.id.btnLogout).setOnClickListener(v -> {
            FirebaseAuth.getInstance().signOut();
            startActivity(new Intent(this, LoginActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK));
            finish();
        });

        dialog.show();
    }

    private void pickAvatarImage() { 
        avatarPicker.launch("image/*"); 
    }

    // ========= Image Upload Methods =========
    private void uploadAvatarToImgBB(android.net.Uri uri) {
        FirebaseUser u = FirebaseAuth.getInstance().getCurrentUser();
        if (u == null) {
            Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show();
            return;
        }

        new Thread(() -> {
            try {
                byte[] bytes = readAllBytes(uri);
                if (bytes.length > 1024 * 1024) {
                    bytes = downscaleJpeg(uri, 85);
                }
                String base64 = android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP);
                String url = uploadToImgBB(base64);

                runOnUiThread(() -> {
                    if (url == null || url.isEmpty()) {
                        Toast.makeText(this, "Upload failed", Toast.LENGTH_LONG).show();
                    } else {
                        db.collection("users").document(u.getUid())
                                .update("avatarUrl", url)
                                .addOnSuccessListener(v -> {
                                    setToolbarAvatar(url);
                                    Toast.makeText(this, "Avatar updated", Toast.LENGTH_SHORT).show();
                                })
                                .addOnFailureListener(e ->
                                        Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show());
                    }
                });
            } catch (Exception e) {
                runOnUiThread(() ->
                        Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_LONG).show());
            }
        }).start();
    }

    @Nullable
    private String uploadToImgBB(String base64) throws Exception {
        String apiKey = "867e88720dc3009d0c75aa561c4f28df"; // ImgBB API key
        URL url = new URL("https://api.imgbb.com/1/upload?key=" + apiKey);
        HttpsURLConnection conn = (HttpsURLConnection) url.openConnection();
        conn.setConnectTimeout(20000);
        conn.setReadTimeout(60000);
        conn.setRequestMethod("POST");
        conn.setDoOutput(true);
        conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8");

        String body = "image=" + URLEncoder.encode(base64, "UTF-8");
        try (OutputStream os = conn.getOutputStream()) {
            os.write(body.getBytes(StandardCharsets.UTF_8));
        }

        int code = conn.getResponseCode();
        InputStream is = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();
        String resp = streamToString(is);

        if (code >= 200 && code < 300) {
            JSONObject j = new JSONObject(resp);
            JSONObject data = j.optJSONObject("data");
            return (data != null) ? data.optString("url", null) : null;
        } else {
            throw new RuntimeException("ImgBB HTTP " + code + ": " + resp);
        }
    }

    private byte[] readAllBytes(android.net.Uri uri) throws Exception {
        try (InputStream is = getContentResolver().openInputStream(uri);
             ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = is.read(buf)) > 0) bos.write(buf, 0, n);
            return bos.toByteArray();
        }
    }

    private String streamToString(InputStream is) throws Exception {
        if (is == null) return "";
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int n;
        while ((n = is.read(buf)) != -1) bos.write(buf, 0, n);
        return bos.toString("UTF-8");
    }

    private byte[] downscaleJpeg(android.net.Uri uri, int quality) throws Exception {
        try (InputStream is = getContentResolver().openInputStream(uri);
             ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
            android.graphics.Bitmap bmp = android.graphics.BitmapFactory.decodeStream(is);
            if (bmp == null) throw new IllegalStateException("can't show image");
            bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, quality, bos);
            return bos.toByteArray();
        }
    }

    /**
     * Load and update the statistics displayed on the main screen
     */
    private void loadStatistics() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            Log.d(TAG, "No user logged in, skipping statistics load");
            return;
        }

        String uid = user.getUid();
        Log.d(TAG, "Loading statistics for user: " + uid);

        // Load challenges to calculate active challenges
        db.collection("users").document(uid).collection("challenges")
            .get()
            .addOnSuccessListener(querySnapshot -> {
                int activeChallenges = 0;
                int completedChallenges = 0;
                int totalCheckins = 0;

                for (com.google.firebase.firestore.QueryDocumentSnapshot doc : querySnapshot) {
                    boolean completed = Boolean.TRUE.equals(doc.getBoolean("completed"));
                    long progressCount = doc.getLong("progressCount") != null ? doc.getLong("progressCount") : 0L;
                    
                    totalCheckins += progressCount;
                    
                    if (completed) {
                        completedChallenges++;
                    } else {
                        activeChallenges++;
                    }
                }

                // Update Active Challenges count
                TextView tvActiveChallenges = findViewById(R.id.tvActiveChallengesCount);
                if (tvActiveChallenges != null) {
                    tvActiveChallenges.setText(String.valueOf(activeChallenges));
                    Log.d(TAG, "Updated Active Challenges: " + activeChallenges);
                }

                // Calculate day streak based on check-ins
                // For now, we'll use a simple calculation based on total check-ins
                // A more sophisticated streak calculation would track consecutive days
                int dayStreak = Math.min(totalCheckins, 30); // Cap at 30 days for display
                
                TextView tvDayStreak = findViewById(R.id.tvDayStreakCount);
                if (tvDayStreak != null) {
                    tvDayStreak.setText(String.valueOf(dayStreak));
                    Log.d(TAG, "Updated Day Streak: " + dayStreak);
                }

                Log.d(TAG, "Statistics loaded - Active: " + activeChallenges + 
                          ", Completed: " + completedChallenges + 
                          ", Total Check-ins: " + totalCheckins);
            })
            .addOnFailureListener(e -> {
                Log.e(TAG, "Failed to load statistics", e);
                // Set default values on error
                TextView tvActiveChallenges = findViewById(R.id.tvActiveChallengesCount);
                TextView tvDayStreak = findViewById(R.id.tvDayStreakCount);
                if (tvActiveChallenges != null) tvActiveChallenges.setText("0");
                if (tvDayStreak != null) tvDayStreak.setText("0");
            });
    }

    @Override protected void onResume() {
        super.onResume();
        Log.d(TAG, "onResume called");
        // Refresh statistics when returning to the main screen
        loadStatistics();
    }
}
