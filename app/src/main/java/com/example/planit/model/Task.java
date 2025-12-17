package com.example.planit.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "tasks")
public class Task {
    @PrimaryKey(autoGenerate = true)
    private long id;

    private String title;
    private String description; // 메모/설명
    private String date; // YYYY-MM-DD (시작일)
    private String endDate; // YYYY-MM-DD (종료일, 기간이 있는 일정용)
    private String time; // HH:mm (nullable)
    private String deadline; // YYYY-MM-DD (마감일)
    private boolean isCompleted;
    private String categoryColor; // Hex color code
    private String category; // Category name
    private long estimatedTime; // Minutes
    private long actualTime; // Seconds (timer recorded)
    private long parentId; // For subtasks (AI breakdown)
    private long createdAt;
    private long updatedAt;

    // Routine/Repeat fields
    private boolean isRoutine; // Is this a repeating task?
    private String repeatDays; // Comma-separated: "mon,tue,wed,thu,fri,sat,sun"
    private String repeatStartDate; // YYYY-MM-DD
    private String repeatEndDate; // YYYY-MM-DD (nullable = forever)

    // Review/Feedback
    private String review; // 완료 후 후기/메모
    private int rating; // 만족도 (1-5, 0=미평가)

    public Task() {
        this.createdAt = System.currentTimeMillis();
        this.updatedAt = System.currentTimeMillis();
        this.isCompleted = false;
        this.categoryColor = "#4CAF50"; // Default green
    }

    // Getters and Setters
    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) {
        this.title = title;
        this.updatedAt = System.currentTimeMillis();
    }

    public String getDescription() { return description; }
    public void setDescription(String description) {
        this.description = description;
        this.updatedAt = System.currentTimeMillis();
    }

    public String getDate() { return date; }
    public void setDate(String date) {
        this.date = date;
        this.updatedAt = System.currentTimeMillis();
    }

    public String getEndDate() { return endDate; }
    public void setEndDate(String endDate) {
        this.endDate = endDate;
        this.updatedAt = System.currentTimeMillis();
    }

    public String getTime() { return time; }
    public void setTime(String time) {
        this.time = time;
        this.updatedAt = System.currentTimeMillis();
    }

    public String getDeadline() { return deadline; }
    public void setDeadline(String deadline) {
        this.deadline = deadline;
        this.updatedAt = System.currentTimeMillis();
    }

    public boolean isCompleted() { return isCompleted; }
    public void setCompleted(boolean completed) {
        isCompleted = completed;
        this.updatedAt = System.currentTimeMillis();
    }

    public String getCategoryColor() { return categoryColor; }
    public void setCategoryColor(String categoryColor) {
        this.categoryColor = categoryColor;
        this.updatedAt = System.currentTimeMillis();
    }

    public String getCategory() { return category; }
    public void setCategory(String category) {
        this.category = category;
        this.updatedAt = System.currentTimeMillis();
    }

    public long getEstimatedTime() { return estimatedTime; }
    public void setEstimatedTime(long estimatedTime) {
        this.estimatedTime = estimatedTime;
        this.updatedAt = System.currentTimeMillis();
    }

    public long getActualTime() { return actualTime; }
    public void setActualTime(long actualTime) {
        this.actualTime = actualTime;
        this.updatedAt = System.currentTimeMillis();
    }

    public long getParentId() { return parentId; }
    public void setParentId(long parentId) {
        this.parentId = parentId;
        this.updatedAt = System.currentTimeMillis();
    }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }

    public long getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(long updatedAt) { this.updatedAt = updatedAt; }

    // Routine getters and setters
    public boolean isRoutine() { return isRoutine; }
    public void setRoutine(boolean routine) {
        isRoutine = routine;
        this.updatedAt = System.currentTimeMillis();
    }

    public String getRepeatDays() { return repeatDays; }
    public void setRepeatDays(String repeatDays) {
        this.repeatDays = repeatDays;
        this.updatedAt = System.currentTimeMillis();
    }

    public String getRepeatStartDate() { return repeatStartDate; }
    public void setRepeatStartDate(String repeatStartDate) {
        this.repeatStartDate = repeatStartDate;
        this.updatedAt = System.currentTimeMillis();
    }

    public String getRepeatEndDate() { return repeatEndDate; }
    public void setRepeatEndDate(String repeatEndDate) {
        this.repeatEndDate = repeatEndDate;
        this.updatedAt = System.currentTimeMillis();
    }

    // Review getters and setters
    public String getReview() { return review; }
    public void setReview(String review) {
        this.review = review;
        this.updatedAt = System.currentTimeMillis();
    }

    public int getRating() { return rating; }
    public void setRating(int rating) {
        this.rating = rating;
        this.updatedAt = System.currentTimeMillis();
    }
}
