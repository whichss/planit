package com.example.planit.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "diaries")
public class Diary {
    @PrimaryKey(autoGenerate = true)
    private long id;

    private String date; // YYYY-MM-DD (하루에 하나)
    private String content; // 일기 내용
    private String mood; // 기분 이모지 코드
    private String imagePath; // 이미지 경로 (nullable)
    private boolean isPrivate; // 나만 보기
    private long createdAt;
    private long updatedAt;

    public Diary() {
        this.createdAt = System.currentTimeMillis();
        this.updatedAt = System.currentTimeMillis();
        this.isPrivate = true;
    }

    // Getters and Setters
    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getDate() { return date; }
    public void setDate(String date) {
        this.date = date;
        this.updatedAt = System.currentTimeMillis();
    }

    public String getContent() { return content; }
    public void setContent(String content) {
        this.content = content;
        this.updatedAt = System.currentTimeMillis();
    }

    public String getMood() { return mood; }
    public void setMood(String mood) {
        this.mood = mood;
        this.updatedAt = System.currentTimeMillis();
    }

    public String getImagePath() { return imagePath; }
    public void setImagePath(String imagePath) {
        this.imagePath = imagePath;
        this.updatedAt = System.currentTimeMillis();
    }

    public boolean isPrivate() { return isPrivate; }
    public void setPrivate(boolean isPrivate) {
        this.isPrivate = isPrivate;
        this.updatedAt = System.currentTimeMillis();
    }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }

    public long getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(long updatedAt) { this.updatedAt = updatedAt; }
}
