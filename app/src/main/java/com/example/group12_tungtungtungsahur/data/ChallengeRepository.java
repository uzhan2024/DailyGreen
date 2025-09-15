package com.example.group12_tungtungtungsahur.data;

import com.example.group12_tungtungtungsahur.Badge;
import com.example.group12_tungtungtungsahur.Challenge;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.*;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public class ChallengeRepository {
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    private String uid() {
        try {
            if (FirebaseAuth.getInstance().getCurrentUser() != null) {
                return FirebaseAuth.getInstance().getCurrentUser().getUid();
            } else {
                // Return a default UID for testing without Firebase
                return "test_user_" + System.currentTimeMillis();
            }
        } catch (Exception e) {
            // Fallback for when Firebase is not initialized
            return "offline_user_" + System.currentTimeMillis();
        }
    }

    private CollectionReference userChallenges() {
        return db.collection("users").document(uid()).collection("challenges");
    }

    private CollectionReference userBadges() {
        return db.collection("users").document(uid()).collection("badges");
    }

    public ListenerRegistration listenChallenges(EventListener<QuerySnapshot> listener) {
        try {
            // Don't use orderBy on startDate as it excludes documents with null values
            // We'll sort the results in the app instead
            return userChallenges()
                    .addSnapshotListener(listener);
        } catch (Exception e) {
            // Handle Firebase not initialized
            e.printStackTrace();
            return null;
        }
    }

    public Task<QuerySnapshot> getChallenges() {
        try {
            // Don't use orderBy on startDate as it excludes documents with null values
            // We'll sort the results in the app instead
            return userChallenges()
                    .get();
        } catch (Exception e) {
            e.printStackTrace();
            return com.google.android.gms.tasks.Tasks.forException(e);
        }
    }

    public Task<DocumentReference> addChallenge(Challenge c) {
        try {
            return userChallenges().add(c);
        } catch (Exception e) {
            e.printStackTrace();
            // Return a failed task for offline mode
            return com.google.android.gms.tasks.Tasks.forException(e);
        }
    }

    public Task<Void> incrementProgress(String challengeId, int by) {
        try {
            DocumentReference ref = userChallenges().document(challengeId);
            Map<String, Object> inc = new HashMap<>();
            inc.put("progressCount", FieldValue.increment(by));
            return ref.update(inc);
        } catch (Exception e) {
            e.printStackTrace();
            return com.google.android.gms.tasks.Tasks.forException(e);
        }
    }

    public Task<Void> markCompletedAndAward(String challengeId, Badge badge) {
        try {
            WriteBatch batch = db.batch();
            DocumentReference cref = userChallenges().document(challengeId);
            batch.update(cref, "completed", true);
            DocumentReference bref = userBadges().document();
            batch.set(bref, badge);
            return batch.commit();
        } catch (Exception e) {
            e.printStackTrace();
            return com.google.android.gms.tasks.Tasks.forException(e);
        }
    }

    public ListenerRegistration listenBadges(EventListener<QuerySnapshot> listener) {
        try {
            return userBadges()
                    .orderBy("unlockedAt", Query.Direction.DESCENDING)
                    .addSnapshotListener(listener);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public Task<Void> addBadge(Badge badge) {
        try {
            return userBadges().add(badge).continueWith(task -> null);
        } catch (Exception e) {
            e.printStackTrace();
            return com.google.android.gms.tasks.Tasks.forException(e);
        }
    }
    
    public Task<Void> updateCompletionStatus(String challengeId, boolean completed) {
        try {
            DocumentReference ref = userChallenges().document(challengeId);
            Map<String, Object> update = new HashMap<>();
            update.put("completed", completed);
            return ref.update(update);
        } catch (Exception e) {
            e.printStackTrace();
            return com.google.android.gms.tasks.Tasks.forException(e);
        }
    }
    
    public Task<Void> updateStartDate(String challengeId, com.google.firebase.Timestamp startDate) {
        try {
            DocumentReference ref = userChallenges().document(challengeId);
            Map<String, Object> update = new HashMap<>();
            update.put("startDate", startDate);
            return ref.update(update);
        } catch (Exception e) {
            e.printStackTrace();
            return com.google.android.gms.tasks.Tasks.forException(e);
        }
    }
    
    public Task<Void> deleteChallenge(String challengeId) {
        try {
            DocumentReference ref = userChallenges().document(challengeId);
            return ref.delete();
        } catch (Exception e) {
            e.printStackTrace();
            return com.google.android.gms.tasks.Tasks.forException(e);
        }
    }
}
