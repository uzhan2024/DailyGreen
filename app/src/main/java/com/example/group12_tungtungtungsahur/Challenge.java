package com.example.group12_tungtungtungsahur;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.ServerTimestamp;

public class Challenge {
    private String id;
    private String name;
    private String description;
    private int goalCount;
    private int progressCount;
    private boolean completed;
    private @ServerTimestamp Timestamp startDate;
    private @ServerTimestamp Timestamp endDate;

    // Default constructor required for Firestore
    public Challenge() {}

    public Challenge(String name, String description, int goalCount) {
        this.name = name;
        this.description = description;
        this.goalCount = goalCount;
        this.progressCount = 0;
        this.completed = false;
        this.startDate = Timestamp.now();
    }

    // Getters and Setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public int getGoalCount() { return goalCount; }
    public void setGoalCount(int goalCount) { this.goalCount = goalCount; }

    public int getProgressCount() { return progressCount; }
    public void setProgressCount(int progressCount) { this.progressCount = progressCount; }

    public boolean isCompleted() { return completed; }
    public void setCompleted(boolean completed) { this.completed = completed; }

    public Timestamp getStartDate() { return startDate; }
    public void setStartDate(Timestamp startDate) { this.startDate = startDate; }

    public Timestamp getEndDate() { return endDate; }
    public void setEndDate(Timestamp endDate) { this.endDate = endDate; }
}

