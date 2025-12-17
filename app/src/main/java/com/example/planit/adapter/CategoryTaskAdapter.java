package com.example.planit.adapter;

import android.content.Context;
import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.planit.R;
import com.example.planit.model.Task;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class CategoryTaskAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int TYPE_HEADER = 0;
    private static final int TYPE_TASK = 1;

    private List<Object> items = new ArrayList<>();
    private OnTaskActionListener listener;
    private Context context;

    public interface OnTaskActionListener {
        void onTaskChecked(Task task, boolean isChecked);
        void onTaskTimerClick(Task task);
        void onTaskMoreClick(Task task, View anchor);
        void onTaskClick(Task task);
        void onAddToCategory(String categoryName, String categoryColor);
        void onCategoryClick(String categoryName, String categoryColor);
    }

    public void setOnTaskActionListener(OnTaskActionListener listener) {
        this.listener = listener;
    }

    public void setTasks(List<Task> tasks) {
        items.clear();

        // Group by category name (not color)
        Map<String, List<Task>> grouped = new LinkedHashMap<>();
        Map<String, String> categoryColors = new LinkedHashMap<>();
        List<Task> noCategory = new ArrayList<>();

        for (Task task : tasks) {
            String categoryName = task.getCategory();
            if (categoryName == null || categoryName.isEmpty()) {
                noCategory.add(task);
            } else {
                if (!grouped.containsKey(categoryName)) {
                    grouped.put(categoryName, new ArrayList<>());
                    categoryColors.put(categoryName, task.getCategoryColor());
                }
                grouped.get(categoryName).add(task);
            }
        }

        // Add grouped items
        for (Map.Entry<String, List<Task>> entry : grouped.entrySet()) {
            String categoryName = entry.getKey();
            String color = categoryColors.getOrDefault(categoryName, "#607D8B");
            items.add(new CategoryHeader(categoryName, color, entry.getValue().size()));
            items.addAll(entry.getValue());
        }

        // Add uncategorized tasks
        if (!noCategory.isEmpty()) {
            items.add(new CategoryHeader("기타", "#607D8B", noCategory.size()));
            items.addAll(noCategory);
        }

        notifyDataSetChanged();
    }

    @Override
    public int getItemViewType(int position) {
        return items.get(position) instanceof CategoryHeader ? TYPE_HEADER : TYPE_TASK;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        context = parent.getContext();
        if (viewType == TYPE_HEADER) {
            View view = LayoutInflater.from(context).inflate(R.layout.item_category_header, parent, false);
            return new HeaderViewHolder(view);
        } else {
            View view = LayoutInflater.from(context).inflate(R.layout.item_task, parent, false);
            return new TaskViewHolder(view);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        if (holder instanceof HeaderViewHolder) {
            CategoryHeader header = (CategoryHeader) items.get(position);
            ((HeaderViewHolder) holder).bind(header);
        } else if (holder instanceof TaskViewHolder) {
            Task task = (Task) items.get(position);
            ((TaskViewHolder) holder).bind(task);
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    // Header ViewHolder
    class HeaderViewHolder extends RecyclerView.ViewHolder {
        View viewCategoryColor;
        TextView tvCategoryName;
        TextView tvCategoryCount;
        TextView btnAddToCategory;

        HeaderViewHolder(@NonNull View itemView) {
            super(itemView);
            viewCategoryColor = itemView.findViewById(R.id.viewCategoryColor);
            tvCategoryName = itemView.findViewById(R.id.tvCategoryName);
            tvCategoryCount = itemView.findViewById(R.id.tvCategoryCount);
            btnAddToCategory = itemView.findViewById(R.id.btnAddToCategory);
        }

        void bind(CategoryHeader header) {
            tvCategoryName.setText(header.name);
            tvCategoryCount.setText(String.valueOf(header.count));

            GradientDrawable drawable = (GradientDrawable) viewCategoryColor.getBackground();
            try {
                drawable.setColor(android.graphics.Color.parseColor(header.color));
            } catch (Exception e) {
                drawable.setColor(ContextCompat.getColor(context, R.color.text_secondary));
            }

            // 카테고리에 새 할일 추가 버튼
            btnAddToCategory.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onAddToCategory(header.name, header.color);
                }
            });

            // 카테고리 이름 클릭 시 변경
            tvCategoryName.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onCategoryClick(header.name, header.color);
                }
            });
        }
    }

    // Task ViewHolder
    class TaskViewHolder extends RecyclerView.ViewHolder {
        TextView tvTaskTitle;
        TextView tvDescription;
        TextView tvDateRange;
        TextView tvTaskTime;
        TextView tvTaskCategory;
        TextView tvDday;
        TextView tvRecordedTime;
        View viewCheckBackground;
        ImageView ivCheck;
        LinearLayout layoutTaskMeta;
        View dividerMeta;
        ImageButton btnTimer;
        ImageButton btnMore;

        TaskViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTaskTitle = itemView.findViewById(R.id.tvTaskTitle);
            tvDescription = itemView.findViewById(R.id.tvDescription);
            tvDateRange = itemView.findViewById(R.id.tvDateRange);
            tvTaskTime = itemView.findViewById(R.id.tvTaskTime);
            tvTaskCategory = itemView.findViewById(R.id.tvTaskCategory);
            tvDday = itemView.findViewById(R.id.tvDday);
            tvRecordedTime = itemView.findViewById(R.id.tvRecordedTime);
            viewCheckBackground = itemView.findViewById(R.id.viewCheckBackground);
            ivCheck = itemView.findViewById(R.id.ivCheck);
            layoutTaskMeta = itemView.findViewById(R.id.layoutTaskMeta);
            dividerMeta = itemView.findViewById(R.id.dividerMeta);
            btnTimer = itemView.findViewById(R.id.btnTimer);
            btnMore = itemView.findViewById(R.id.btnMore);
        }

        void bind(Task task) {
            tvTaskTitle.setText(task.getTitle());

            // Description (메모)
            if (task.getDescription() != null && !task.getDescription().isEmpty()) {
                tvDescription.setText(task.getDescription());
                tvDescription.setVisibility(View.VISIBLE);
            } else {
                tvDescription.setVisibility(View.GONE);
            }

            // 기간 일정 날짜 범위 표시
            if (task.getEndDate() != null && !task.getEndDate().isEmpty()) {
                String dateRange = formatDateRange(task.getDate(), task.getEndDate());
                tvDateRange.setText(dateRange);
                tvDateRange.setVisibility(View.VISIBLE);
            } else {
                tvDateRange.setVisibility(View.GONE);
            }

            // Completed state
            if (task.isCompleted()) {
                tvTaskTitle.setPaintFlags(tvTaskTitle.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
                tvTaskTitle.setTextColor(ContextCompat.getColor(context, R.color.text_disabled));
                tvDescription.setTextColor(ContextCompat.getColor(context, R.color.text_disabled));
                viewCheckBackground.setBackgroundResource(R.drawable.bg_checkbox_checked);
                ivCheck.setVisibility(View.VISIBLE);
            } else {
                tvTaskTitle.setPaintFlags(tvTaskTitle.getPaintFlags() & (~Paint.STRIKE_THRU_TEXT_FLAG));
                tvTaskTitle.setTextColor(ContextCompat.getColor(context, R.color.text_primary));
                tvDescription.setTextColor(ContextCompat.getColor(context, R.color.text_tertiary));
                viewCheckBackground.setBackgroundResource(R.drawable.bg_checkbox_unchecked);
                ivCheck.setVisibility(View.GONE);

                // Category color for checkbox
                if (task.getCategoryColor() != null) {
                    try {
                        GradientDrawable drawable = (GradientDrawable) viewCheckBackground.getBackground();
                        drawable.setStroke(dpToPx(2), android.graphics.Color.parseColor(task.getCategoryColor()));
                    } catch (Exception ignored) {}
                }
            }

            // Time
            boolean hasTime = task.getTime() != null && !task.getTime().isEmpty();
            if (hasTime) {
                layoutTaskMeta.setVisibility(View.VISIBLE);
                tvTaskTime.setVisibility(View.VISIBLE);
                tvTaskTime.setText(formatTime(task.getTime()));
            } else {
                layoutTaskMeta.setVisibility(View.GONE);
            }

            tvTaskCategory.setVisibility(View.GONE);
            dividerMeta.setVisibility(View.GONE);

            // 기록된 시간 표시
            if (task.getActualTime() > 0) {
                layoutTaskMeta.setVisibility(View.VISIBLE);
                tvRecordedTime.setVisibility(View.VISIBLE);
                tvRecordedTime.setText(formatRecordedTime(task.getActualTime()));
            } else {
                tvRecordedTime.setVisibility(View.GONE);
            }

            // D-day display
            if (task.getDeadline() != null && !task.getDeadline().isEmpty() && !task.isCompleted()) {
                int dday = calculateDday(task.getDeadline());
                tvDday.setVisibility(View.VISIBLE);
                if (dday == 0) {
                    tvDday.setText("D-Day");
                    tvDday.setTextColor(ContextCompat.getColor(context, R.color.error));
                    tvDday.setBackgroundResource(R.drawable.bg_dday_badge);
                } else if (dday > 0) {
                    tvDday.setText("D-" + dday);
                    if (dday <= 3) {
                        tvDday.setTextColor(ContextCompat.getColor(context, R.color.error));
                        tvDday.setBackgroundResource(R.drawable.bg_dday_badge);
                    } else {
                        tvDday.setTextColor(ContextCompat.getColor(context, R.color.primary));
                        tvDday.setBackgroundResource(R.drawable.bg_dday_badge_normal);
                    }
                } else {
                    tvDday.setText("D+" + Math.abs(dday));
                    tvDday.setTextColor(ContextCompat.getColor(context, R.color.text_disabled));
                    tvDday.setBackgroundResource(R.drawable.bg_dday_badge_past);
                }
            } else {
                tvDday.setVisibility(View.GONE);
            }

            // Click listeners
            viewCheckBackground.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onTaskChecked(task, !task.isCompleted());
                }
            });

            btnTimer.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onTaskTimerClick(task);
                }
            });

            btnMore.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onTaskMoreClick(task, v);
                }
            });

            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onTaskClick(task);
                }
            });
        }

        private String formatTime(String time) {
            if (time == null || time.isEmpty()) return "";
            try {
                SimpleDateFormat inputFormat = new SimpleDateFormat("HH:mm", Locale.getDefault());
                SimpleDateFormat outputFormat = new SimpleDateFormat("a h:mm", Locale.KOREAN);
                Date date = inputFormat.parse(time);
                return date != null ? outputFormat.format(date) : time;
            } catch (ParseException e) {
                return time;
            }
        }

        private int dpToPx(int dp) {
            float density = context.getResources().getDisplayMetrics().density;
            return Math.round(dp * density);
        }

        private int calculateDday(String deadline) {
            try {
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
                Date deadlineDate = sdf.parse(deadline);
                Date today = sdf.parse(sdf.format(new Date()));
                if (deadlineDate != null && today != null) {
                    long diff = deadlineDate.getTime() - today.getTime();
                    return (int) (diff / (1000 * 60 * 60 * 24));
                }
            } catch (ParseException e) {
                e.printStackTrace();
            }
            return 0;
        }

        /**
         * 기록된 시간을 읽기 쉬운 형식으로 변환 (초 단위 입력)
         */
        private String formatRecordedTime(long seconds) {
            long hours = seconds / 3600;
            long minutes = (seconds % 3600) / 60;

            if (hours > 0) {
                if (minutes > 0) {
                    return hours + "h " + minutes + "m";
                }
                return hours + "h";
            } else if (minutes > 0) {
                return minutes + "m";
            } else {
                return seconds + "s";
            }
        }

        /**
         * 기간 일정의 날짜 범위를 포맷팅
         */
        private String formatDateRange(String startDate, String endDate) {
            try {
                SimpleDateFormat inputFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
                SimpleDateFormat outputFormat = new SimpleDateFormat("M/d", Locale.getDefault());

                Date start = inputFormat.parse(startDate);
                Date end = inputFormat.parse(endDate);

                if (start != null && end != null) {
                    return outputFormat.format(start) + " ~ " + outputFormat.format(end);
                }
            } catch (ParseException e) {
                e.printStackTrace();
            }
            return startDate + " ~ " + endDate;
        }
    }

    // Category Header Model
    static class CategoryHeader {
        String name;
        String color;
        int count;

        CategoryHeader(String name, String color, int count) {
            this.name = name;
            this.color = color;
            this.count = count;
        }
    }
}
