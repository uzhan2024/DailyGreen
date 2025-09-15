package com.example.group12_tungtungtungsahur;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.ServerTimestamp;

public class Badge {
    private String id;
    private String name;
    private String imageUrl;
    private String description;
    private @ServerTimestamp Timestamp unlockedAt;

    // Default constructor required for Firestore
    public Badge() {}

    public Badge(String id, String name, String imageUrl, String description) {
        this.id = id;
        this.name = name;
        this.imageUrl = imageUrl;
        this.description = description;
        this.unlockedAt = Timestamp.now();
    }

    // Getters and Setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Timestamp getUnlockedAt() { return unlockedAt; }
    public void setUnlockedAt(Timestamp unlockedAt) { this.unlockedAt = unlockedAt; }
}

