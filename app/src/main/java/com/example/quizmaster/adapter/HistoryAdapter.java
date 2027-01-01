package com.example.quizmaster.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.quizmaster.R;
import com.example.quizmaster.model.HistoryItem;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Adapter RecyclerView pour l'historique des tentatives de quiz (item_history.xml).
 */
public class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.HistoryViewHolder> {

    private final List<HistoryItem> items = new ArrayList<>();

    public void submitList(List<HistoryItem> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public HistoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_history, parent, false);
        return new HistoryViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull HistoryViewHolder holder, int position) {
        HistoryItem item = items.get(position);
        Context context = holder.itemView.getContext();

        holder.tvQuizTitle.setText(item.getQuizTitle());
        holder.tvSubmittedAt.setText(item.getSubmittedAt());
        holder.tvHistoryPercentage.setText(String.format(Locale.FRANCE, "%d %%", item.getPercentage()));

        if (item.getPercentage() >= 80) {
            holder.tvHistoryPercentage.setBackgroundResource(R.drawable.bg_success_badge);
            holder.tvHistoryPercentage.setTextColor(ContextCompat.getColor(context, R.color.quiz_success_dark));
        } else if (item.getPercentage() < 50) {
            holder.tvHistoryPercentage.setBackgroundResource(R.drawable.bg_error_box);
            holder.tvHistoryPercentage.setTextColor(ContextCompat.getColor(context, R.color.quiz_error_dark));
        } else {
            holder.tvHistoryPercentage.setBackgroundResource(R.drawable.bg_primary_badge);
            holder.tvHistoryPercentage.setTextColor(ContextCompat.getColor(context, R.color.quiz_primary_dark));
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    public static class HistoryViewHolder extends RecyclerView.ViewHolder {

        final TextView tvQuizTitle;
        final TextView tvSubmittedAt;
        final TextView tvHistoryPercentage;

        HistoryViewHolder(@NonNull View itemView) {
            super(itemView);
            tvQuizTitle = itemView.findViewById(R.id.tv_quiz_title);
            tvSubmittedAt = itemView.findViewById(R.id.tv_submitted_at);
            tvHistoryPercentage = itemView.findViewById(R.id.tv_history_percentage);
        }
    }
}
