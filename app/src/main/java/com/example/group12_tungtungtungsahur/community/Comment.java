package com.example.group12_tungtungtungsahur.community;

import com.google.firebase.Timestamp;

public class Comment {
    private String id;
    private String author;
    private String text;
    private Timestamp timestamp;

    public Comment() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getAuthor() { return author; }
    public void setAuthor(String author) { this.author = author; }
    public String getText() { return text; }
    public void setText(String text) { this.text = text; }
    public Timestamp getTimestamp() { return timestamp; }
    public void setTimestamp(Timestamp timestamp) { this.timestamp = timestamp; }
}
