package com.example.planit.adapter;

import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.planit.R;
import com.example.planit.model.Task;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class TimelineAdapter extends RecyclerView.Adapter<TimelineAdapter.TimelineViewHolder> {

    public interface OnTaskClickListener {
        void onTaskClick(Task task);
        void onTaskLongClick(Task task);
        void onTaskChecked(Task task, boolean isChecked);
    }

    private List<Task> tasks = new ArrayList<>();
    private OnTaskClickListener listener;

    public void setOnTaskClickListener(OnTaskClickListener listener) {
        this.listener = listener;
    }

    public void setTasks(List<Task> tasks) {
        // 시간순으로 정렬
        this.tasks = new ArrayList<>(tasks);
        Collections.sort(this.tasks, (t1, t2) -> {
            String time1 = t1.getTime() != null ? t1.getTime() : "23:59";
            String time2 = t2.getTime() != null ? t2.getTime() : "23:59";
            return time1.compareTo(time2);
        });
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public TimelineViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_timeline, parent, false);
        return new TimelineViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TimelineViewHolder holder, int position) {
        Task task = tasks.get(position);
        holder.bind(task, position, getItemCount());
    }

    @Override
    public int getItemCount() {
        return tasks.size();
    }

    class TimelineViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvTime;
        private final View viewLineTop;
        private final View viewDot;
        private final View viewLineBottom;
        private final View viewColor;
        private final TextView tvTitle;
        private final TextView tvDuration;
        private final View layoutCheck;
        private final View viewCheckBorder;
        private final ImageView ivCheck;

        public TimelineViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTime = itemView.findViewById(R.id.tvTime);
            viewLineTop = itemView.findViewById(R.id.viewLineTop);
            viewDot = itemView.findViewById(R.id.viewDot);
            viewLineBottom = itemView.findViewById(R.id.viewLineBottom);
            viewColor = itemView.findViewById(R.id.viewColor);
            tvTitle = itemView.findViewById(R.id.tvTitle);
            tvDuration = itemView.findViewById(R.id.tvDuration);
            layoutCheck = itemView.findViewById(R.id.layoutCheck);
            viewCheckBorder = itemView.findViewById(R.id.viewCheckBorder);
            ivCheck = itemView.findViewById(R.id.ivCheck);
        }

        public void bind(Task task, int position, int totalCount) {
            // 시간 표시
            if (task.getTime() != null && !task.getTime().isEmpty()) {
                tvTime.setText(formatTime(task.getTime()));
                tvTime.setVisibility(View.VISIBLE);
            } else {
                tvTime.setText("종일");
                tvTime.setVisibility(View.VISIBLE);
            }

            // 타임라인 연결선
            viewLineTop.setVisibility(position == 0 ? View.INVISIBLE : View.VISIBLE);
            viewLineBottom.setVisibility(position == totalCount - 1 ? View.INVISIBLE : View.VISIBLE);

            // 완료 상태에 따른 dot 색상
            GradientDrawable dotDrawable = (GradientDrawable) viewDot.getBackground();
            if (task.isCompleted()) {
                dotDrawable.setColor(ContextCompat.getColor(itemView.getContext(), R.color.success));
            } else if (isTaskOverdue(task)) {
                dotDrawable.setColor(ContextCompat.getColor(itemView.getContext(), R.color.error));
            } else {
                dotDrawable.setColor(ContextCompat.getColor(itemView.getContext(), R.color.primary));
            }

            // 카테고리 색상
            GradientDrawable colorDrawable = (GradientDrawable) viewColor.getBackground();
            if (task.getCategoryColor() != null && !task.getCategoryColor().isEmpty()) {
                try {
                    colorDrawable.setColor(android.graphics.Color.parseColor(task.getCategoryColor()));
                } catch (Exception e) {
                    colorDrawable.setColor(ContextCompat.getColor(itemView.getContext(), R.color.primary));
                }
            } else {
                colorDrawable.setColor(ContextCompat.getColor(itemView.getContext(), R.color.primary));
            }

            // 제목
            tvTitle.setText(task.getTitle());
            if (task.isCompleted()) {
                tvTitle.setAlpha(0.5f);
            } else {
                tvTitle.setAlpha(1.0f);
            }

            // 기간 일정 날짜 범위 표시
            if (task.getEndDate() != null && !task.getEndDate().isEmpty()) {
                tvDuration.setText(formatDateRange(task.getDate(), task.getEndDate()));
                tvDuration.setVisibility(View.VISIBLE);
            } else {
                tvDuration.setVisibility(View.GONE);
            }

            // 완료 상태에 따른 체크박스 표시
            if (task.isCompleted()) {
                viewCheckBorder.setBackgroundResource(R.drawable.bg_checkbox_checked);
                ivCheck.setVisibility(View.VISIBLE);
            } else {
                viewCheckBorder.setBackgroundResource(R.drawable.bg_checkbox_unchecked);
                ivCheck.setVisibility(View.GONE);
            }

            // 체크박스 클릭 리스너
            layoutCheck.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onTaskChecked(task, !task.isCompleted());
                }
            });

            // 클릭 리스너
            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onTaskClick(task);
                }
            });

            itemView.setOnLongClickListener(v -> {
                if (listener != null) {
                    listener.onTaskLongClick(task);
                }
                return true;
            });
        }

        private String formatTime(String time) {
            try {
                SimpleDateFormat input = new SimpleDateFormat("HH:mm", Locale.getDefault());
                SimpleDateFormat output = new SimpleDateFormat("a h:mm", Locale.KOREAN);
                Date date = input.parse(time);
                return output.format(date);
            } catch (Exception e) {
                return time;
            }
        }

        private boolean isTaskOverdue(Task task) {
            if (task.getTime() == null || task.getTime().isEmpty()) {
                return false;
            }
            try {
                SimpleDateFormat sdf = new SimpleDateFormat("HH:mm", Locale.getDefault());
                Date taskTime = sdf.parse(task.getTime());
                Date now = sdf.parse(sdf.format(new Date()));
                return taskTime.before(now);
            } catch (Exception e) {
                return false;
            }
        }

        private String formatDateRange(String startDate, String endDate) {
            try {
                SimpleDateFormat inputFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
                SimpleDateFormat outputFormat = new SimpleDateFormat("M/d", Locale.getDefault());

                Date start = inputFormat.parse(startDate);
                Date end = inputFormat.parse(endDate);

                if (start != null && end != null) {
                    return outputFormat.format(start) + " ~ " + outputFormat.format(end);
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
            return startDate + " ~ " + endDate;
        }
    }
}
