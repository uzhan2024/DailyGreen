package com.example.group12_tungtungtungsahur.ui.challenge;

import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.group12_tungtungtungsahur.Challenge;
import com.example.group12_tungtungtungsahur.R;
import com.example.group12_tungtungtungsahur.data.ChallengeRepository;
import com.example.group12_tungtungtungsahur.data.MockDataProvider;
import com.example.group12_tungtungtungsahur.data.PredefinedChallenges;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.firebase.firestore.*;
import java.util.ArrayList;
import java.util.List;

public class ChallengesListActivity extends AppCompatActivity {
    private static final String TAG = "ChallengesListActivity";
    private ChallengeRepository repo;
    private ChallengeAdapter adapter;
    private ListenerRegistration reg;
    private TextView tvActiveChallenges;
    private TextView tvCompletedChallenges;
    
    // Filter state
    private enum FilterType { ALL, ACTIVE, COMPLETED }
    private FilterType currentFilter = FilterType.ALL;
    private List<Challenge> allChallenges = new ArrayList<>();
    private com.google.android.material.button.MaterialButton btnFilterAll;
    private com.google.android.material.button.MaterialButton btnFilterActive;
    private com.google.android.material.button.MaterialButton btnFilterCompleted;

    @Override protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(TAG, "onCreate called");
        
        try {
            setContentView(R.layout.activity_challenges_list);
            Log.d(TAG, "Layout set successfully");

            // Set up toolbar with close button functionality
            MaterialToolbar toolbar = findViewById(R.id.toolbar);
            if (toolbar != null) {
                toolbar.setNavigationOnClickListener(v -> {
                    Log.d(TAG, "Close button clicked");
                    finish(); // Close the activity and return to previous screen
                });
                Log.d(TAG, "Toolbar close button listener set");
            } else {
                Log.e(TAG, "Toolbar not found!");
            }

            // Layout is working if we reach this point
            Log.d(TAG, "Layout loaded successfully");

            try {
                repo = new ChallengeRepository();
                Log.d(TAG, "Repository created");
            } catch (Exception e) {
                Log.e(TAG, "Failed to create repository", e);
                // Continue with null repo - will use mock data
            }
            
            RecyclerView rv = findViewById(R.id.rvChallenges);
            if (rv != null) {
                Log.d(TAG, "RecyclerView found");
                
                rv.setLayoutManager(new LinearLayoutManager(this));
                Log.d(TAG, "LayoutManager set");
                
                adapter = new ChallengeAdapter(
                    // View details click handler
                    c -> {
                        try {
                            Log.d(TAG, "Challenge clicked: " + (c != null ? c.getName() : "null"));
                            if (c != null) {
                                ChallengeDetailActivity.start(this, c);
                            } else {
                                Log.e(TAG, "Challenge object is null");
                                Toast.makeText(this, "Error: Challenge data is invalid", Toast.LENGTH_SHORT).show();
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "Error starting ChallengeDetailActivity", e);
                            Toast.makeText(this, "Failed to open challenge: " + e.getMessage(), Toast.LENGTH_LONG).show();
                        }
                    },
                    // Check-in click handler
                    c -> {
                        try {
                            Log.d(TAG, "Check-in clicked for: " + (c != null ? c.getName() : "null"));
                            if (c != null) {
                                handleCheckIn(c);
                            } else {
                                Log.e(TAG, "Challenge object is null for check-in");
                                Toast.makeText(this, "Error: Challenge data is invalid", Toast.LENGTH_SHORT).show();
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "Error handling check-in", e);
                            Toast.makeText(this, "Failed to check in: " + e.getMessage(), Toast.LENGTH_LONG).show();
                        }
                    },
                    // Delete click handler
                    c -> {
                        try {
                            Log.d(TAG, "Delete clicked for: " + (c != null ? c.getName() : "null"));
                            if (c != null) {
                                handleDeleteChallenge(c);
                            } else {
                                Log.e(TAG, "Challenge object is null for delete");
                                Toast.makeText(this, "Error: Challenge data is invalid", Toast.LENGTH_SHORT).show();
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "Error handling delete", e);
                            Toast.makeText(this, "Failed to delete challenge: " + e.getMessage(), Toast.LENGTH_LONG).show();
                        }
                    }
                );
                Log.d(TAG, "Adapter created");
                
                rv.setAdapter(adapter);
                Log.d(TAG, "Adapter set");
            } else {
                Log.e(TAG, "RecyclerView not found!");
            }
            
            // Initialize filter buttons
            btnFilterAll = findViewById(R.id.btnFilterAll);
            btnFilterActive = findViewById(R.id.btnFilterActive);
            btnFilterCompleted = findViewById(R.id.btnFilterCompleted);
            
            if (btnFilterAll == null || btnFilterActive == null || btnFilterCompleted == null) {
                Log.e(TAG, "Filter buttons not found!");
            } else {
                Log.d(TAG, "Filter buttons initialized");
                setupFilterButtons();
            }
            
            // Add Random Challenge button
            Button btnAddRandomChallenge = findViewById(R.id.btnAddRandomChallenge);
            if (btnAddRandomChallenge != null) {
                Log.d(TAG, "Add random challenge button found");
                
                btnAddRandomChallenge.setOnClickListener(v -> {
                    Log.d(TAG, "Add random challenge button clicked");
                    addRandomChallenge();
                });
            } else {
                Log.e(TAG, "Add random challenge button not found!");
            }
            
            // Add Custom Challenge button
            Button btnAddCustomChallenge = findViewById(R.id.btnAddCustomChallenge);
            if (btnAddCustomChallenge != null) {
                Log.d(TAG, "Add custom challenge button found");
                
                btnAddCustomChallenge.setOnClickListener(v -> {
                    Log.d(TAG, "Add custom challenge button clicked");
                    showCustomChallengeDialog();
                });
            } else {
                Log.e(TAG, "Add custom challenge button not found!");
            }
            
            // Initialize summary card TextViews
            tvActiveChallenges = findViewById(R.id.tvActiveChallenges);
            tvCompletedChallenges = findViewById(R.id.tvCompletedChallenges);
            if (tvActiveChallenges != null && tvCompletedChallenges != null) {
                Log.d(TAG, "Summary card TextViews found");
            } else {
                Log.e(TAG, "Summary card TextViews not found!");
            }
            
            Log.d(TAG, "onCreate completed successfully");
            
        } catch (Exception e) {
            Log.e(TAG, "Error in onCreate", e);
            // Create a simple fallback layout
            TextView fallbackView = new TextView(this);
            fallbackView.setText("ChallengesListActivity - Error occurred: " + e.getMessage());
            fallbackView.setTextSize(16);
            fallbackView.setPadding(20, 20, 20, 20);
            setContentView(fallbackView);
        }
    }
    
    /**
     * Sets up the filter buttons with click listeners
     */
    private void setupFilterButtons() {
        // Set initial state - All button is selected
        updateFilterButtonStates();
        
        btnFilterAll.setOnClickListener(v -> {
            Log.d(TAG, "Filter All clicked");
            currentFilter = FilterType.ALL;
            updateFilterButtonStates();
            applyFilter();
        });
        
        btnFilterActive.setOnClickListener(v -> {
            Log.d(TAG, "Filter Active clicked");
            currentFilter = FilterType.ACTIVE;
            updateFilterButtonStates();
            applyFilter();
        });
        
        btnFilterCompleted.setOnClickListener(v -> {
            Log.d(TAG, "Filter Completed clicked");
            currentFilter = FilterType.COMPLETED;
            updateFilterButtonStates();
            applyFilter();
        });
    }
    
    /**
     * Updates the visual state of filter buttons
     */
    private void updateFilterButtonStates() {
        // Reset all buttons to default state
        btnFilterAll.setBackgroundColor(android.graphics.Color.TRANSPARENT);
        btnFilterActive.setBackgroundColor(android.graphics.Color.TRANSPARENT);
        btnFilterCompleted.setBackgroundColor(android.graphics.Color.TRANSPARENT);
        
        btnFilterAll.setTextColor(getResources().getColor(R.color.primary_green));
        btnFilterActive.setTextColor(getResources().getColor(R.color.secondary_blue));
        btnFilterCompleted.setTextColor(getResources().getColor(R.color.accent_orange));
        
        // Highlight the selected button
        switch (currentFilter) {
            case ALL:
                btnFilterAll.setBackgroundColor(getResources().getColor(R.color.primary_green));
                btnFilterAll.setTextColor(android.graphics.Color.WHITE);
                break;
            case ACTIVE:
                btnFilterActive.setBackgroundColor(getResources().getColor(R.color.secondary_blue));
                btnFilterActive.setTextColor(android.graphics.Color.WHITE);
                break;
            case COMPLETED:
                btnFilterCompleted.setBackgroundColor(getResources().getColor(R.color.accent_orange));
                btnFilterCompleted.setTextColor(android.graphics.Color.WHITE);
                break;
        }
    }
    
    /**
     * Applies the current filter to the challenges list
     */
    private void applyFilter() {
        if (adapter == null) {
            Log.w(TAG, "Adapter is null, cannot apply filter");
            return;
        }
        
        List<Challenge> filteredChallenges = new ArrayList<>();
        
        switch (currentFilter) {
            case ALL:
                filteredChallenges.addAll(allChallenges);
                Log.d(TAG, "Showing all challenges: " + filteredChallenges.size());
                break;
            case ACTIVE:
                for (Challenge challenge : allChallenges) {
                    if (!challenge.isCompleted()) {
                        filteredChallenges.add(challenge);
                    }
                }
                Log.d(TAG, "Showing active challenges: " + filteredChallenges.size());
                break;
            case COMPLETED:
                for (Challenge challenge : allChallenges) {
                    if (challenge.isCompleted()) {
                        filteredChallenges.add(challenge);
                    }
                }
                Log.d(TAG, "Showing completed challenges: " + filteredChallenges.size());
                break;
        }
        
        adapter.submit(filteredChallenges);
    }
    
    /**
     * Updates the summary cards with current active and completed challenge counts
     */
    private void updateSummaryCards(List<Challenge> challenges) {
        if (tvActiveChallenges == null || tvCompletedChallenges == null) {
            Log.w(TAG, "Summary card TextViews not initialized");
            return;
        }
        
        int activeCount = 0;
        int completedCount = 0;
        
        for (Challenge challenge : challenges) {
            if (challenge.isCompleted()) {
                completedCount++;
            } else {
                activeCount++;
            }
        }
        
        tvActiveChallenges.setText(String.valueOf(activeCount));
        tvCompletedChallenges.setText(String.valueOf(completedCount));
        
        Log.d(TAG, "Updated summary cards - Active: " + activeCount + ", Completed: " + completedCount);
    }
    
    /**
     * Updates summary cards using the current adapter data
     */
    private void updateSummaryCardsFromAdapter() {
        if (adapter != null) {
            List<Challenge> currentChallenges = adapter.getCurrentList();
            updateSummaryCards(currentChallenges);
        }
    }
    
    private void addRandomChallenge() {
        Log.d(TAG, "addRandomChallenge called");
        try {
            Challenge randomChallenge = PredefinedChallenges.getRandomChallenge();
            Log.d(TAG, "Random challenge created: " + randomChallenge.getName());
            
            if (repo == null) {
                Log.d(TAG, "Repository is null, cannot add challenge to Firebase");
                android.widget.Toast.makeText(this, "Challenge created (offline mode)", android.widget.Toast.LENGTH_SHORT).show();
                return;
            }
            
            repo.addChallenge(randomChallenge).addOnSuccessListener(documentReference -> {
                Log.d(TAG, "Challenge added successfully");
                android.widget.Toast.makeText(this, "Challenge added successfully!", android.widget.Toast.LENGTH_SHORT).show();
            }).addOnFailureListener(e -> {
                Log.e(TAG, "Failed to add challenge", e);
                e.printStackTrace();
                android.widget.Toast.makeText(this, "Failed to add challenge: " + e.getMessage(), android.widget.Toast.LENGTH_LONG).show();
            });
        } catch (Exception e) {
            Log.e(TAG, "Error in addRandomChallenge", e);
            android.widget.Toast.makeText(this, "Error creating challenge: " + e.getMessage(), android.widget.Toast.LENGTH_LONG).show();
        }
    }
    
    private void showCustomChallengeDialog() {
        Log.d(TAG, "showCustomChallengeDialog called");
        try {
            // Create a custom dialog layout
            android.view.LayoutInflater inflater = getLayoutInflater();
            android.view.View dialogView = inflater.inflate(R.layout.dialog_custom_challenge, null);
            
            // Get input fields
            android.widget.EditText etName = dialogView.findViewById(R.id.etChallengeName);
            android.widget.EditText etDescription = dialogView.findViewById(R.id.etChallengeDescription);
            android.widget.EditText etGoalDays = dialogView.findViewById(R.id.etGoalDays);
            
            // Create and show dialog
            androidx.appcompat.app.AlertDialog.Builder builder = new androidx.appcompat.app.AlertDialog.Builder(this);
            builder.setTitle("Create Custom Challenge")
                   .setView(dialogView)
                   .setPositiveButton("Create", (dialog, which) -> {
                       try {
                           String name = etName.getText().toString().trim();
                           String description = etDescription.getText().toString().trim();
                           String goalDaysStr = etGoalDays.getText().toString().trim();
                           
                           // Validate inputs
                           if (name.isEmpty()) {
                               Toast.makeText(this, "Please enter a challenge name", Toast.LENGTH_SHORT).show();
                               return;
                           }
                           if (description.isEmpty()) {
                               Toast.makeText(this, "Please enter a description", Toast.LENGTH_SHORT).show();
                               return;
                           }
                           if (goalDaysStr.isEmpty()) {
                               Toast.makeText(this, "Please enter goal days", Toast.LENGTH_SHORT).show();
                               return;
                           }
                           
                           int goalDays;
                           try {
                               goalDays = Integer.parseInt(goalDaysStr);
                               if (goalDays <= 0) {
                                   Toast.makeText(this, "Goal days must be greater than 0", Toast.LENGTH_SHORT).show();
                                   return;
                               }
                           } catch (NumberFormatException e) {
                               Toast.makeText(this, "Please enter a valid number for goal days", Toast.LENGTH_SHORT).show();
                               return;
                           }
                           
                           // Create custom challenge
                           createCustomChallenge(name, description, goalDays);
                           
                       } catch (Exception e) {
                           Log.e(TAG, "Error creating custom challenge", e);
                           Toast.makeText(this, "Error creating challenge: " + e.getMessage(), Toast.LENGTH_LONG).show();
                       }
                   })
                   .setNegativeButton("Cancel", (dialog, which) -> {
                       Log.d(TAG, "Custom challenge creation cancelled");
                   })
                   .show();
                   
        } catch (Exception e) {
            Log.e(TAG, "Error showing custom challenge dialog", e);
            Toast.makeText(this, "Error showing dialog: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
    
    private void createCustomChallenge(String name, String description, int goalDays) {
        Log.d(TAG, "createCustomChallenge called: " + name);
        try {
            // Create a new Challenge object
            Challenge customChallenge = new Challenge();
            customChallenge.setName(name);
            customChallenge.setDescription(description);
            customChallenge.setGoalCount(goalDays);
            customChallenge.setProgressCount(0);
            customChallenge.setCompleted(false);
            customChallenge.setStartDate(com.google.firebase.Timestamp.now());
            
            if (repo == null) {
                Log.d(TAG, "Repository is null, cannot add custom challenge to Firebase");
                Toast.makeText(this, "Custom challenge created (offline mode)", Toast.LENGTH_SHORT).show();
                return;
            }
            
            repo.addChallenge(customChallenge).addOnSuccessListener(documentReference -> {
                Log.d(TAG, "Custom challenge added successfully");
                Toast.makeText(this, "Custom challenge '" + name + "' created successfully!", Toast.LENGTH_SHORT).show();
                // Refresh challenges to ensure the new challenge is counted in statistics
                refreshChallenges();
            }).addOnFailureListener(e -> {
                Log.e(TAG, "Failed to add custom challenge", e);
                e.printStackTrace();
                Toast.makeText(this, "Failed to add custom challenge: " + e.getMessage(), Toast.LENGTH_LONG).show();
            });
        } catch (Exception e) {
            Log.e(TAG, "Error in createCustomChallenge", e);
            Toast.makeText(this, "Error creating custom challenge: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
    
    private void handleCheckIn(Challenge challenge) {
        Log.d(TAG, "handleCheckIn called for: " + challenge.getName());
        try {
            // Check if challenge is already completed
            if (challenge.isCompleted()) {
                Toast.makeText(this, "This challenge is already completed! 🎉", Toast.LENGTH_SHORT).show();
                return;
            }
            
            // Get current date to track daily check-ins
            java.text.SimpleDateFormat dateFormat = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault());
            String today = dateFormat.format(new java.util.Date());
            
            // Check if user already checked in today (simple check using shared preferences)
            String checkInKey = "checkin_" + challenge.getId() + "_" + today;
            android.content.SharedPreferences prefs = getSharedPreferences("challenge_checkins", MODE_PRIVATE);
            
            if (prefs.getBoolean(checkInKey, false)) {
                Toast.makeText(this, "You've already checked in today! Come back tomorrow. 😊", Toast.LENGTH_SHORT).show();
                return;
            }
            
            if (repo == null) {
                Log.d(TAG, "Repository is null, updating locally");
                // Update challenge locally
                challenge.setProgressCount(challenge.getProgressCount() + 1);
                
                // Mark today as checked in
                prefs.edit().putBoolean(checkInKey, true).apply();
                
                // Update UI
                if (adapter != null) {
                    adapter.notifyDataSetChanged();
                }
                
                // Check if challenge is completed
                if (challenge.getProgressCount() >= challenge.getGoalCount() && !challenge.isCompleted()) {
                    challenge.setCompleted(true);
                    Toast.makeText(this, "🎉 Challenge completed: " + challenge.getName(), Toast.LENGTH_LONG).show();
                    // Update summary cards when challenge is completed
                    updateSummaryCardsFromAdapter();
                    // Try to sync completion status with Firebase if possible
                    syncCompletionStatusToFirebase(challenge);
                } else {
                    Toast.makeText(this, "✅ Daily check-in successful! Progress: " + challenge.getProgressCount() + "/" + challenge.getGoalCount(), Toast.LENGTH_SHORT).show();
                }
                return;
            }
            
            // Update progress in Firebase
            repo.incrementProgress(challenge.getId(), 1).addOnSuccessListener(a -> {
                Log.d(TAG, "Check-in successful in Firebase");
                challenge.setProgressCount(challenge.getProgressCount() + 1);
                
                // Mark today as checked in
                prefs.edit().putBoolean(checkInKey, true).apply();
                
                // Update UI
                if (adapter != null) {
                    adapter.notifyDataSetChanged();
                }
                
                // Check if challenge is completed
                if (challenge.getProgressCount() >= challenge.getGoalCount() && !challenge.isCompleted()) {
                    challenge.setCompleted(true);
                    Toast.makeText(this, "🎉 Challenge completed: " + challenge.getName(), Toast.LENGTH_LONG).show();
                    // Update summary cards when challenge is completed
                    updateSummaryCardsFromAdapter();
                    // Also trigger a refresh to ensure Firebase data is up to date
                    refreshChallenges();
                } else {
                    Toast.makeText(this, "✅ Daily check-in successful! Progress: " + challenge.getProgressCount() + "/" + challenge.getGoalCount(), Toast.LENGTH_SHORT).show();
                }
            }).addOnFailureListener(e -> {
                Log.e(TAG, "Failed to check-in in Firebase", e);
                // Still update locally as fallback
                challenge.setProgressCount(challenge.getProgressCount() + 1);
                prefs.edit().putBoolean(checkInKey, true).apply();
                if (adapter != null) {
                    adapter.notifyDataSetChanged();
                }
                Toast.makeText(this, "✅ Daily check-in successful (offline mode)!", Toast.LENGTH_SHORT).show();
            });
        } catch (Exception e) {
            Log.e(TAG, "Error in handleCheckIn", e);
            Toast.makeText(this, "Error checking in: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    @Override protected void onStart() {
        super.onStart();
        Log.d(TAG, "onStart called");
        
        try {
            if (repo == null) {
                Log.d(TAG, "Repository is null, loading mock data");
                if (adapter != null) {
                    List<Challenge> mockChallenges = MockDataProvider.getMockChallenges();
                    // Store all challenges for filtering
                    allChallenges.clear();
                    allChallenges.addAll(mockChallenges);
                    // Apply current filter
                    applyFilter();
                    // Update summary cards with mock challenges
                    updateSummaryCards(mockChallenges);
                }
                return;
            }
            
            reg = repo.listenChallenges((snap, e) -> {
                if (e != null) {
                    Log.e(TAG, "Firebase error", e);
                    return;
                }
                if (snap == null) {
                    Log.d(TAG, "Firebase snapshot is null");
                    return;
                }
                
                List<Challenge> list = new ArrayList<>();
                for (DocumentSnapshot d : snap.getDocuments()) {
                    Challenge c = d.toObject(Challenge.class);
                    if (c != null) { 
                        c.setId(d.getId()); 
                        list.add(c); 
                    }
                }
                
                // Sort challenges by startDate (newest first), handling null values
                list.sort((c1, c2) -> {
                    if (c1.getStartDate() == null && c2.getStartDate() == null) return 0;
                    if (c1.getStartDate() == null) return 1; // null values go to end
                    if (c2.getStartDate() == null) return -1;
                    return c2.getStartDate().compareTo(c1.getStartDate()); // descending order
                });
                
                Log.d(TAG, "Loaded " + list.size() + " challenges from Firebase");
                
                // Debug logging to track challenge details
                for (Challenge c : list) {
                    Log.d(TAG, "Challenge: " + c.getName() + 
                          ", Completed: " + c.isCompleted() + 
                          ", StartDate: " + (c.getStartDate() != null ? c.getStartDate().toString() : "null"));
                }
                
                // Store all challenges for filtering
                allChallenges.clear();
                allChallenges.addAll(list);
                
                if (adapter != null) {
                    // Apply current filter instead of showing all
                    applyFilter();
                }
                // Update summary cards with all challenges (not filtered)
                updateSummaryCards(list);
                // Fix any sync issues with completed challenges
                fixCompletedChallengesSync();
                // Fix any challenges missing startDate
                fixMissingStartDates();
                // Fix any challenges with 100% progress but not marked as completed
                fixAutoCompletion();
            });
            
            // If Firebase is not available, show empty list
            if (reg == null) {
                Log.d(TAG, "Firebase not available, loading mock data");
                // Load mock data for testing
                if (adapter != null) {
                    List<Challenge> mockChallenges = MockDataProvider.getMockChallenges();
                    // Store all challenges for filtering
                    allChallenges.clear();
                    allChallenges.addAll(mockChallenges);
                    // Apply current filter
                    applyFilter();
                    // Update summary cards with mock challenges
                    updateSummaryCards(mockChallenges);
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Error in onStart", e);
            // Load mock data as fallback
            if (adapter != null) {
                List<Challenge> mockChallenges = MockDataProvider.getMockChallenges();
                // Store all challenges for filtering
                allChallenges.clear();
                allChallenges.addAll(mockChallenges);
                // Apply current filter
                applyFilter();
                // Update summary cards with mock challenges
                updateSummaryCards(mockChallenges);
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
     * Manually refresh challenges from Firebase to ensure data is up to date
     */
    private void refreshChallenges() {
        Log.d(TAG, "refreshChallenges called");
        if (repo == null) {
            Log.w(TAG, "Repository is null, cannot refresh challenges");
            return;
        }
        
        // Force a refresh by getting challenges directly
        repo.getChallenges().addOnSuccessListener(querySnapshot -> {
            List<Challenge> list = new ArrayList<>();
            for (DocumentSnapshot d : querySnapshot.getDocuments()) {
                Challenge c = d.toObject(Challenge.class);
                if (c != null) { 
                    c.setId(d.getId()); 
                    list.add(c); 
                }
            }
            
            // Sort challenges by startDate (newest first), handling null values
            list.sort((c1, c2) -> {
                if (c1.getStartDate() == null && c2.getStartDate() == null) return 0;
                if (c1.getStartDate() == null) return 1; // null values go to end
                if (c2.getStartDate() == null) return -1;
                return c2.getStartDate().compareTo(c1.getStartDate()); // descending order
            });
            
            Log.d(TAG, "Refreshed " + list.size() + " challenges from Firebase");
            
            // Store all challenges for filtering
            allChallenges.clear();
            allChallenges.addAll(list);
            
            if (adapter != null) {
                // Apply current filter instead of showing all
                applyFilter();
            }
            // Update summary cards with all challenges (not filtered)
            updateSummaryCards(list);
            // Fix any sync issues with completed challenges
            fixCompletedChallengesSync();
            // Fix any challenges missing startDate
            fixMissingStartDates();
            // Fix any challenges with 100% progress but not marked as completed
            fixAutoCompletion();
        }).addOnFailureListener(e -> {
            Log.e(TAG, "Failed to refresh challenges", e);
        });
    }
    
    /**
     * Syncs the completion status of a challenge to Firebase
     */
    private void syncCompletionStatusToFirebase(Challenge challenge) {
        if (repo == null || challenge.getId() == null) {
            Log.w(TAG, "Cannot sync completion status - repo or challenge ID is null");
            return;
        }
        
        try {
            // Update the completion status in Firebase
            repo.updateCompletionStatus(challenge.getId(), true)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Successfully synced completion status to Firebase for challenge: " + challenge.getName());
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to sync completion status to Firebase", e);
                });
        } catch (Exception e) {
            Log.e(TAG, "Error syncing completion status to Firebase", e);
        }
    }
    
    /**
     * Fixes any challenges that are completed locally but not synced to Firebase
     * This method should be called when the activity starts to ensure data consistency
     */
    private void fixCompletedChallengesSync() {
        if (repo == null || adapter == null) {
            Log.w(TAG, "Cannot fix sync - repo or adapter is null");
            return;
        }
        
        List<Challenge> challenges = adapter.getCurrentList();
        for (Challenge challenge : challenges) {
            if (challenge.isCompleted() && challenge.getId() != null) {
                // Check if this challenge needs to be synced to Firebase
                Log.d(TAG, "Checking if challenge needs sync: " + challenge.getName());
                syncCompletionStatusToFirebase(challenge);
            }
        }
    }
    
    /**
     * Fixes any challenges that are missing startDate field
     * This ensures all challenges are properly included in Firebase queries
     */
    private void fixMissingStartDates() {
        if (repo == null || adapter == null) {
            Log.w(TAG, "Cannot fix start dates - repo or adapter is null");
            return;
        }
        
        List<Challenge> challenges = adapter.getCurrentList();
        for (Challenge challenge : challenges) {
            if (challenge.getStartDate() == null && challenge.getId() != null) {
                Log.d(TAG, "Fixing missing startDate for challenge: " + challenge.getName());
                // Set startDate to current time if missing
                challenge.setStartDate(com.google.firebase.Timestamp.now());
                // Update in Firebase
                syncStartDateToFirebase(challenge);
            }
        }
    }
    
    /**
     * Fixes any challenges that have 100% progress but are not marked as completed
     * This ensures data consistency between progress and completion status
     */
    private void fixAutoCompletion() {
        if (repo == null || adapter == null) {
            Log.w(TAG, "Cannot fix auto completion - repo or adapter is null");
            return;
        }
        
        List<Challenge> challenges = adapter.getCurrentList();
        for (Challenge challenge : challenges) {
            if (challenge.getId() != null && !challenge.isCompleted()) {
                int progressPercent = (int) Math.min(100,
                    Math.round((challenge.getProgressCount() * 100f) / Math.max(1, challenge.getGoalCount())));
                
                if (progressPercent >= 100) {
                    Log.d(TAG, "Auto-completing challenge with 100% progress: " + challenge.getName());
                    challenge.setCompleted(true);
                    // Sync completion status to Firebase
                    syncCompletionStatusToFirebase(challenge);
                }
            }
        }
    }
    
    /**
     * Syncs the startDate of a challenge to Firebase
     */
    private void syncStartDateToFirebase(Challenge challenge) {
        if (repo == null || challenge.getId() == null) {
            Log.w(TAG, "Cannot sync startDate - repo or challenge ID is null");
            return;
        }
        
        try {
            // Update the startDate in Firebase
            repo.updateStartDate(challenge.getId(), challenge.getStartDate())
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Successfully synced startDate to Firebase for challenge: " + challenge.getName());
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to sync startDate to Firebase", e);
                });
        } catch (Exception e) {
            Log.e(TAG, "Error syncing startDate to Firebase", e);
        }
    }
    
    /**
     * Handles deletion of a challenge with confirmation dialog
     */
    private void handleDeleteChallenge(Challenge challenge) {
        if (challenge == null) {
            Log.e(TAG, "Challenge is null, cannot delete");
            Toast.makeText(this, "Error: Challenge data is invalid", Toast.LENGTH_SHORT).show();
            return;
        }
        
        if (challenge.isCompleted()) {
            Toast.makeText(this, "Cannot delete completed challenges", Toast.LENGTH_SHORT).show();
            return;
        }
        
        // Show confirmation dialog
        new androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Delete Challenge")
            .setMessage("Are you sure you want to delete '" + challenge.getName() + "'? This action cannot be undone.")
            .setPositiveButton("Delete", (dialog, which) -> {
                deleteChallenge(challenge);
            })
            .setNegativeButton("Cancel", (dialog, which) -> {
                // Do nothing, just dismiss the dialog
            })
            .show();
    }
    
    /**
     * Deletes a challenge from Firebase
     */
    private void deleteChallenge(Challenge challenge) {
        if (repo == null || challenge.getId() == null) {
            Log.w(TAG, "Cannot delete challenge - repo or challenge ID is null");
            Toast.makeText(this, "Cannot delete challenge (offline mode)", Toast.LENGTH_SHORT).show();
            return;
        }
        
        try {
            repo.deleteChallenge(challenge.getId())
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Successfully deleted challenge: " + challenge.getName());
                    Toast.makeText(this, "Challenge '" + challenge.getName() + "' deleted successfully!", Toast.LENGTH_SHORT).show();
                    // Refresh the challenges list to update the UI
                    refreshChallenges();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to delete challenge", e);
                    Toast.makeText(this, "Failed to delete challenge: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
        } catch (Exception e) {
            Log.e(TAG, "Error deleting challenge", e);
            Toast.makeText(this, "Error deleting challenge: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
}
