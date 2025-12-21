package com.example.planit.adapter;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.planit.R;
import com.example.planit.model.CalendarDay;
import com.example.planit.model.MultiDayEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CalendarAdapter extends RecyclerView.Adapter<CalendarAdapter.DayViewHolder> {

    private List<CalendarDay> days = new ArrayList<>();
    private String selectedDate = "";
    private String todayDate = "";
    private Map<String, Integer> completedTaskCounts = new HashMap<>();
    private Map<String, Integer> totalTaskCounts = new HashMap<>();
    private List<MultiDayEvent> multiDayEvents = new ArrayList<>();
    private OnDateClickListener listener;
    private Context context;
    private int expandedItemHeight = 0; // 0이면 wrap_content

    public interface OnDateClickListener {
        void onDateClick(String date);
    }

    public void setOnDateClickListener(OnDateClickListener listener) {
        this.listener = listener;
    }

    public void setDays(List<CalendarDay> days) {
        this.days = days;
        notifyDataSetChanged();
    }

    public void setSelectedDate(String date) {
        this.selectedDate = date;
        notifyDataSetChanged();
    }

    public void setTodayDate(String date) {
        this.todayDate = date;
    }

    public void setTaskCounts(Map<String, Integer> completed, Map<String, Integer> total) {
        this.completedTaskCounts = completed;
        this.totalTaskCounts = total;
        notifyDataSetChanged();
    }

    public void setMultiDayEvents(List<MultiDayEvent> events) {
        this.multiDayEvents = events != null ? events : new ArrayList<>();
        notifyDataSetChanged();
    }

    public void setExpandedItemHeight(int height) {
        this.expandedItemHeight = height;
        notifyDataSetChanged();
    }

    public int getExpandedItemHeight() {
        return expandedItemHeight;
    }

    public void updateDateTaskCount(String date, int completed, int total) {
        completedTaskCounts.put(date, completed);
        totalTaskCounts.put(date, total);
        for (int i = 0; i < days.size(); i++) {
            if (days.get(i).getDate() != null && days.get(i).getDate().equals(date)) {
                notifyItemChanged(i);
                break;
            }
        }
    }

    @NonNull
    @Override
    public DayViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        context = parent.getContext();
        View view = LayoutInflater.from(context).inflate(R.layout.item_calendar_day, parent, false);
        return new DayViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull DayViewHolder holder, int position) {
        CalendarDay day = days.get(position);

        ViewGroup.LayoutParams params = holder.itemView.getLayoutParams();
        if (expandedItemHeight > 0) {
            params.height = expandedItemHeight;
        } else {
            params.height = ViewGroup.LayoutParams.WRAP_CONTENT;
        }
        holder.itemView.setLayoutParams(params);

        if (day.getDay() == 0) {
            holder.tvDay.setText("");
            holder.viewBackground.setVisibility(View.INVISIBLE);
            holder.layoutDots.removeAllViews();
            holder.layoutEventBars.removeAllViews();
            holder.itemView.setClickable(false);
            return;
        }

        holder.tvDay.setText(String.valueOf(day.getDay()));
        holder.itemView.setClickable(true);

        String date = day.getDate();
        boolean isSelected = date != null && date.equals(selectedDate);
        boolean isToday = date != null && date.equals(todayDate);

        if (isSelected) {
            holder.viewBackground.setVisibility(View.VISIBLE);
            holder.viewBackground.setBackgroundResource(R.drawable.bg_calendar_day);
            holder.tvDay.setTextColor(ContextCompat.getColor(context, R.color.white));
        } else if (isToday) {
            holder.viewBackground.setVisibility(View.VISIBLE);
            holder.viewBackground.setBackgroundResource(R.drawable.bg_calendar_today);
            holder.tvDay.setTextColor(ContextCompat.getColor(context, R.color.text_primary));
        } else {
            holder.viewBackground.setVisibility(View.INVISIBLE);
            int dayOfWeek = position % 7;
            if (dayOfWeek == 0) { // Sunday
                holder.tvDay.setTextColor(ContextCompat.getColor(context, R.color.calendar_weekend));
            } else if (dayOfWeek == 6) { // Saturday
                holder.tvDay.setTextColor(ContextCompat.getColor(context, R.color.primary));
            } else {
                holder.tvDay.setTextColor(ContextCompat.getColor(context, R.color.text_primary));
            }
        }

        holder.layoutDots.removeAllViews();
        if (date != null) {
            int completedCount = completedTaskCounts.getOrDefault(date, 0);
            int totalCount = totalTaskCounts.getOrDefault(date, 0);

            int dotsToShow = Math.min(completedCount, 3);
            for (int i = 0; i < dotsToShow; i++) {
                View dot = new View(context);
                LinearLayout.LayoutParams dotParams = new LinearLayout.LayoutParams(
                        dpToPx(5), dpToPx(5)
                );
                dotParams.setMargins(dpToPx(1), 0, dpToPx(1), 0);
                dot.setLayoutParams(dotParams);

                GradientDrawable drawable = new GradientDrawable();
                drawable.setShape(GradientDrawable.OVAL);
                drawable.setColor(ContextCompat.getColor(context, R.color.success));
                dot.setBackground(drawable);

                holder.layoutDots.addView(dot);
            }

            if (totalCount > 0 && completedCount == totalCount) {
                holder.viewBackground.setVisibility(View.VISIBLE);
                if (!isSelected) {
                    holder.viewBackground.setBackgroundResource(R.drawable.bg_calendar_completed);
                }
            }
        }

        holder.layoutEventBars.removeAllViews();
        if (date != null && multiDayEvents != null) {
            int eventCount = 0;
            for (MultiDayEvent event : multiDayEvents) {
                if (event.containsDate(date) && eventCount < 2) { // Max 2 events per day
                    View eventBar = createEventBar(event, date, position);
                    holder.layoutEventBars.addView(eventBar);
                    eventCount++;
                }
            }
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null && date != null) {
                listener.onDateClick(date);
            }
        });
    }

    private View createEventBar(MultiDayEvent event, String date, int position) {
        View eventBar = new View(context);

        int height = dpToPx(4);
        int width = LinearLayout.LayoutParams.MATCH_PARENT;
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(width, height);
        params.setMargins(0, dpToPx(1), 0, 0);

        int dayOfWeek = position % 7;
        boolean isStart = event.isStartDate(date);
        boolean isEnd = event.isEndDate(date);
        boolean isWeekStart = dayOfWeek == 0; // Sunday
        boolean isWeekEnd = dayOfWeek == 6; // Saturday

        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.RECTANGLE);

        try {
            int color = Color.parseColor(event.getColor());
            drawable.setColor(color);
        } catch (Exception e) {
            drawable.setColor(Color.parseColor("#FF9500")); // 기본 주황색
        }

        float radius = dpToPx(2);
        float[] radii;

        if (isStart && isEnd) {
            radii = new float[]{radius, radius, radius, radius, radius, radius, radius, radius};
        } else if (isStart || isWeekStart) {
            radii = new float[]{radius, radius, 0, 0, 0, 0, radius, radius};
            params.setMargins(dpToPx(2), dpToPx(1), 0, 0);
        } else if (isEnd || isWeekEnd) {
            radii = new float[]{0, 0, radius, radius, radius, radius, 0, 0};
            params.setMargins(0, dpToPx(1), dpToPx(2), 0);
        } else {
            radii = new float[]{0, 0, 0, 0, 0, 0, 0, 0};
        }

        drawable.setCornerRadii(radii);
        eventBar.setBackground(drawable);
        eventBar.setLayoutParams(params);

        return eventBar;
    }

    @Override
    public int getItemCount() {
        return days.size();
    }

    private int dpToPx(int dp) {
        float density = context.getResources().getDisplayMetrics().density;
        return Math.round(dp * density);
    }

    static class DayViewHolder extends RecyclerView.ViewHolder {
        TextView tvDay;
        View viewBackground;
        LinearLayout layoutDots;
        LinearLayout layoutEventBars;

        DayViewHolder(@NonNull View itemView) {
            super(itemView);
            tvDay = itemView.findViewById(R.id.tvDay);
            viewBackground = itemView.findViewById(R.id.viewBackground);
            layoutDots = itemView.findViewById(R.id.layoutDots);
            layoutEventBars = itemView.findViewById(R.id.layoutEventBars);
        }
    }
}
