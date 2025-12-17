package com.example.planit.model;

public class CalendarDay {
    private int day; // 0 for empty cells
    private String date; // YYYY-MM-DD format

    public CalendarDay(int day, String date) {
        this.day = day;
        this.date = date;
    }

    public int getDay() {
        return day;
    }

    public void setDay(int day) {
        this.day = day;
    }

    public String getDate() {
        return date;
    }

    public void setDate(String date) {
        this.date = date;
    }
}
