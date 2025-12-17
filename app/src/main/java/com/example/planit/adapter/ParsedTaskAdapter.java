package com.example.planit.adapter;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.planit.R;
import com.example.planit.model.SmartTask;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class ParsedTaskAdapter extends RecyclerView.Adapter<ParsedTaskAdapter.ViewHolder> {

    private List<SmartTask> tasks = new ArrayList<>();
    private Set<Integer> selectedPositions = new HashSet<>();

    public void setTasks(List<SmartTask> tasks) {
        this.tasks = tasks;
        selectedPositions.clear();
        // Select all by default
        for (int i = 0; i < tasks.size(); i++) {
            selectedPositions.add(i);
        }
        notifyDataSetChanged();
    }

    public List<SmartTask> getSelectedTasks() {
        List<SmartTask> selected = new ArrayList<>();
        for (int position : selectedPositions) {
            if (position < tasks.size()) {
                selected.add(tasks.get(position));
            }
        }
        return selected;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_parsed_task, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        SmartTask task = tasks.get(position);

        holder.tvTitle.setText(task.getTitle());

        // 날짜 표시 (기간이 있으면 시작~종료 형식으로)
        if (task.getEndDate() != null && !task.getEndDate().isEmpty()) {
            holder.tvDate.setText(task.getDate() + " ~ " + task.getEndDate());
        } else {
            holder.tvDate.setText(task.getDate());
        }

        // 메모/설명 표시
        if (task.getDescription() != null && !task.getDescription().isEmpty()) {
            holder.tvDescription.setVisibility(View.VISIBLE);
            holder.tvDescription.setText(task.getDescription());
        } else {
            holder.tvDescription.setVisibility(View.GONE);
        }

        if (task.getTime() != null && !task.getTime().isEmpty()) {
            holder.tvTime.setVisibility(View.VISIBLE);
            holder.tvTime.setText(task.getTime());
        } else {
            holder.tvTime.setVisibility(View.GONE);
        }

        // 카테고리 표시
        if (task.getCategory() != null && !task.getCategory().isEmpty()) {
            holder.tvCategory.setVisibility(View.VISIBLE);
            holder.tvCategory.setText(task.getCategory());

            // 카테고리별 색상 적용
            String color = getCategoryColor(task.getCategory());
            GradientDrawable bg = (GradientDrawable) holder.tvCategory.getBackground();
            bg.setColor(Color.parseColor(color));
        } else {
            holder.tvCategory.setVisibility(View.GONE);
        }

        holder.cbSelect.setChecked(selectedPositions.contains(position));

        holder.cbSelect.setOnCheckedChangeListener((buttonView, isChecked) -> {
            int adapterPosition = holder.getAdapterPosition();
            if (adapterPosition != RecyclerView.NO_POSITION) {
                if (isChecked) {
                    selectedPositions.add(adapterPosition);
                } else {
                    selectedPositions.remove(adapterPosition);
                }
            }
        });
    }

    @Override
    public int getItemCount() {
        return tasks.size();
    }

    /**
     * 카테고리 이름에 따른 기본 색상 반환
     */
    private String getCategoryColor(String categoryName) {
        switch (categoryName) {
            case "회사":
            case "업무":
            case "회의":
                return "#3182F6"; // 파란색
            case "학교":
            case "학습":
            case "공부":
                return "#5856D6"; // 보라색
            case "개인":
            case "약속":
                return "#FF9500"; // 주황색
            case "건강":
            case "운동":
                return "#34C759"; // 녹색
            case "여행":
            case "휴가":
                return "#FF6B6B"; // 빨간색
            case "생활":
            case "집안일":
                return "#FF2D55"; // 분홍색
            case "자기계발":
                return "#AF52DE"; // 자주색
            case "취미":
                return "#00C7BE"; // 청록색
            default:
                return "#8E8E93"; // 회색
        }
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        CheckBox cbSelect;
        TextView tvTitle;
        TextView tvDescription;
        TextView tvDate;
        TextView tvTime;
        TextView tvCategory;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            cbSelect = itemView.findViewById(R.id.cbSelect);
            tvTitle = itemView.findViewById(R.id.tvTitle);
            tvDescription = itemView.findViewById(R.id.tvDescription);
            tvDate = itemView.findViewById(R.id.tvDate);
            tvTime = itemView.findViewById(R.id.tvTime);
            tvCategory = itemView.findViewById(R.id.tvCategory);
        }
    }
}
