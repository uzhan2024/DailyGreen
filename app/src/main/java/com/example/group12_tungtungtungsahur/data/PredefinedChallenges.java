package com.example.group12_tungtungtungsahur.data;

import com.example.group12_tungtungtungsahur.Challenge;
import java.util.ArrayList;
import java.util.List;

public class PredefinedChallenges {
    
    public static List<Challenge> getDefaultChallenges() {
        List<Challenge> challenges = new ArrayList<>();
        
        // Plastic-Free Week Challenge
        challenges.add(new Challenge(
            "Plastic-Free Week",
            "Avoid using single-use plastic items for 7 days. Use reusable bags, bottles, and containers.",
            7
        ));
        
        // Water Conservation Challenge
        challenges.add(new Challenge(
            "Water Saver",
            "Reduce your daily water usage by taking shorter showers and fixing leaks.",
            5
        ));
        
        // Energy Conservation Challenge
        challenges.add(new Challenge(
            "Energy Efficient",
            "Turn off lights and unplug devices when not in use for 10 days.",
            10
        ));
        
        // Recycling Challenge
        challenges.add(new Challenge(
            "Recycling Champion",
            "Properly sort and recycle all recyclable materials for 14 days.",
            14
        ));
        
        // Transportation Challenge
        challenges.add(new Challenge(
            "Green Commuter",
            "Use walking, cycling, or public transport instead of driving for 5 days.",
            5
        ));
        
        // Meat-Free Challenge
        challenges.add(new Challenge(
            "Plant-Based Week",
            "Follow a vegetarian or vegan diet for 7 days to reduce carbon footprint.",
            7
        ));
        
        return challenges;
    }
    
    public static Challenge getRandomChallenge() {
        List<Challenge> challenges = getDefaultChallenges();
        int randomIndex = (int) (Math.random() * challenges.size());
        return challenges.get(randomIndex);
    }
}
