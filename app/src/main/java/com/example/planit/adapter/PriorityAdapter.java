package com.example.planit.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.planit.R;

import java.util.ArrayList;
import java.util.List;

public class PriorityAdapter extends RecyclerView.Adapter<PriorityAdapter.ViewHolder> {

    private List<PriorityItem> items = new ArrayList<>();

    public void setItems(List<PriorityItem> items) {
        this.items = items;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_priority, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        PriorityItem item = items.get(position);
        holder.tvPriority.setText(String.valueOf(item.priority));
        holder.tvTitle.setText(item.title);
        holder.tvReason.setText(item.reason);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvPriority, tvTitle, tvReason;

        ViewHolder(View view) {
            super(view);
            tvPriority = view.findViewById(R.id.tvPriority);
            tvTitle = view.findViewById(R.id.tvTitle);
            tvReason = view.findViewById(R.id.tvReason);
        }
    }

    public static class PriorityItem {
        public String title;
        public int priority;
        public String reason;

        public PriorityItem(String title, int priority, String reason) {
            this.title = title;
            this.priority = priority;
            this.reason = reason;
        }
    }
}
