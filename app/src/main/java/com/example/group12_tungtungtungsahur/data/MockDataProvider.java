package com.example.group12_tungtungtungsahur.data;

import com.example.group12_tungtungtungsahur.Badge;
import com.example.group12_tungtungtungsahur.Challenge;
import com.google.firebase.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class MockDataProvider {
    
    public static List<Challenge> getMockChallenges() {
        List<Challenge> challenges = new ArrayList<>();
        
        Challenge challenge1 = new Challenge("Plastic-Free Week", "Avoid single-use plastic for 7 days", 7);
        challenge1.setId("mock_challenge_1");
        challenge1.setProgressCount(3);
        challenges.add(challenge1);
        
        Challenge challenge2 = new Challenge("Water Saver", "Reduce daily water usage", 5);
        challenge2.setId("mock_challenge_2");
        challenge2.setProgressCount(5);
        challenge2.setCompleted(true);
        challenges.add(challenge2);
        
        return challenges;
    }
    
    public static List<Badge> getMockBadges() {
        List<Badge> badges = new ArrayList<>();
        
        Badge badge1 = new Badge("mock_badge_1", "Water Saver", "https://i.imgur.com/8w0.png", "Completed water conservation challenge!");
        badge1.setUnlockedAt(Timestamp.now());
        badges.add(badge1);
        
        return badges;
    }
}
