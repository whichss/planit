package com.example.planit.model;

/**
 * 다중일 이벤트 (날짜 범위가 있는 일정)
 * 캘린더에 바 형태로 표시하기 위한 모델
 */
public class MultiDayEvent {
    private long taskId;
    private String title;
    private String startDate; // YYYY-MM-DD
    private String endDate; // YYYY-MM-DD
    private String color;
    private String category;

    public MultiDayEvent(long taskId, String title, String startDate, String endDate, String color, String category) {
        this.taskId = taskId;
        this.title = title;
        this.startDate = startDate;
        this.endDate = endDate;
        this.color = color;
        this.category = category;
    }

    public long getTaskId() {
        return taskId;
    }

    public String getTitle() {
        return title;
    }

    public String getStartDate() {
        return startDate;
    }

    public String getEndDate() {
        return endDate;
    }

    public String getColor() {
        return color;
    }

    public String getCategory() {
        return category;
    }

    /**
     * 특정 날짜가 이 이벤트 기간에 포함되는지 확인
     */
    public boolean containsDate(String date) {
        if (startDate == null || endDate == null || date == null) {
            return false;
        }
        return date.compareTo(startDate) >= 0 && date.compareTo(endDate) <= 0;
    }

    /**
     * 특정 날짜가 시작일인지 확인
     */
    public boolean isStartDate(String date) {
        return startDate != null && startDate.equals(date);
    }

    /**
     * 특정 날짜가 종료일인지 확인
     */
    public boolean isEndDate(String date) {
        return endDate != null && endDate.equals(date);
    }

    /**
     * 특정 날짜가 중간 날짜인지 확인 (시작/종료 제외)
     */
    public boolean isMiddleDate(String date) {
        return containsDate(date) && !isStartDate(date) && !isEndDate(date);
    }
}
