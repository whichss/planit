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
import java.util.List;
import java.util.Locale;

public class TaskAdapter extends RecyclerView.Adapter<TaskAdapter.TaskViewHolder> {

    private List<Task> tasks = new ArrayList<>();
    private OnTaskActionListener listener;
    private Context context;

    public interface OnTaskActionListener {
        void onTaskChecked(Task task, boolean isChecked);
        void onTaskTimerClick(Task task);
        void onTaskMoreClick(Task task, View anchor);
        void onTaskClick(Task task);
    }

    public void setOnTaskActionListener(OnTaskActionListener listener) {
        this.listener = listener;
    }

    public void setTasks(List<Task> tasks) {
        this.tasks = tasks;
        notifyDataSetChanged();
    }

    public void updateTask(Task task) {
        for (int i = 0; i < tasks.size(); i++) {
            if (tasks.get(i).getId() == task.getId()) {
                tasks.set(i, task);
                notifyItemChanged(i);
                break;
            }
        }
    }

    @NonNull
    @Override
    public TaskViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        context = parent.getContext();
        View view = LayoutInflater.from(context).inflate(R.layout.item_task, parent, false);
        return new TaskViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TaskViewHolder holder, int position) {
        Task task = tasks.get(position);

        // Title
        holder.tvTaskTitle.setText(task.getTitle());

        // Completed state
        if (task.isCompleted()) {
            holder.tvTaskTitle.setPaintFlags(holder.tvTaskTitle.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            holder.tvTaskTitle.setTextColor(ContextCompat.getColor(context, R.color.text_disabled));
            holder.viewCheckBackground.setBackgroundResource(R.drawable.bg_checkbox_checked);
            holder.ivCheck.setVisibility(View.VISIBLE);
        } else {
            holder.tvTaskTitle.setPaintFlags(holder.tvTaskTitle.getPaintFlags() & (~Paint.STRIKE_THRU_TEXT_FLAG));
            holder.tvTaskTitle.setTextColor(ContextCompat.getColor(context, R.color.text_primary));
            holder.viewCheckBackground.setBackgroundResource(R.drawable.bg_checkbox_unchecked);
            holder.ivCheck.setVisibility(View.GONE);
        }

        // Category color for checkbox
        if (task.getCategoryColor() != null && !task.isCompleted()) {
            try {
                GradientDrawable drawable = (GradientDrawable) holder.viewCheckBackground.getBackground();
                drawable.setStroke(dpToPx(2), android.graphics.Color.parseColor(task.getCategoryColor()));
            } catch (Exception ignored) {}
        }

        // Time and category
        boolean hasTime = task.getTime() != null && !task.getTime().isEmpty();
        boolean hasCategory = task.getCategory() != null && !task.getCategory().isEmpty();

        if (hasTime || hasCategory) {
            holder.layoutTaskMeta.setVisibility(View.VISIBLE);

            if (hasTime) {
                holder.tvTaskTime.setVisibility(View.VISIBLE);
                holder.tvTaskTime.setText(formatTime(task.getTime()));
            } else {
                holder.tvTaskTime.setVisibility(View.GONE);
            }

            if (hasCategory) {
                holder.tvTaskCategory.setVisibility(View.VISIBLE);
                holder.tvTaskCategory.setText(task.getCategory());
            } else {
                holder.tvTaskCategory.setVisibility(View.GONE);
            }

            holder.dividerMeta.setVisibility(hasTime && hasCategory ? View.VISIBLE : View.GONE);
        } else {
            holder.layoutTaskMeta.setVisibility(View.GONE);
        }

        // Recorded time (actualTime is in seconds)
        if (task.getActualTime() > 0) {
            holder.tvRecordedTime.setVisibility(View.VISIBLE);
            holder.tvRecordedTime.setText(formatRecordedTime(task.getActualTime()));
        } else {
            holder.tvRecordedTime.setVisibility(View.GONE);
        }

        // Click listeners
        holder.viewCheckBackground.setOnClickListener(v -> {
            if (listener != null) {
                listener.onTaskChecked(task, !task.isCompleted());
            }
        });

        holder.btnTimer.setOnClickListener(v -> {
            if (listener != null) {
                listener.onTaskTimerClick(task);
            }
        });

        holder.btnMore.setOnClickListener(v -> {
            if (listener != null) {
                listener.onTaskMoreClick(task, v);
            }
        });

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onTaskClick(task);
            }
        });
    }

    @Override
    public int getItemCount() {
        return tasks.size();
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

    private String formatRecordedTime(long seconds) {
        long hours = seconds / 3600;
        long minutes = (seconds % 3600) / 60;

        if (hours > 0 && minutes > 0) {
            return hours + "h " + minutes + "m";
        } else if (hours > 0) {
            return hours + "h";
        } else if (minutes > 0) {
            return minutes + "m";
        } else {
            return seconds + "s";
        }
    }

    private int dpToPx(int dp) {
        float density = context.getResources().getDisplayMetrics().density;
        return Math.round(dp * density);
    }

    static class TaskViewHolder extends RecyclerView.ViewHolder {
        TextView tvTaskTitle;
        TextView tvTaskTime;
        TextView tvTaskCategory;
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
            tvTaskTime = itemView.findViewById(R.id.tvTaskTime);
            tvTaskCategory = itemView.findViewById(R.id.tvTaskCategory);
            tvRecordedTime = itemView.findViewById(R.id.tvRecordedTime);
            viewCheckBackground = itemView.findViewById(R.id.viewCheckBackground);
            ivCheck = itemView.findViewById(R.id.ivCheck);
            layoutTaskMeta = itemView.findViewById(R.id.layoutTaskMeta);
            dividerMeta = itemView.findViewById(R.id.dividerMeta);
            btnTimer = itemView.findViewById(R.id.btnTimer);
            btnMore = itemView.findViewById(R.id.btnMore);
        }
    }
}
