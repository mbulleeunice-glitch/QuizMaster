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
import com.example.quizmaster.model.CorrectionItem;

import java.util.ArrayList;
import java.util.List;

/**
 * Adapter RecyclerView pour les corrections détaillées d'un quiz (item_correction.xml).
 */
public class CorrectionAdapter extends RecyclerView.Adapter<CorrectionAdapter.CorrectionViewHolder> {

    private final List<CorrectionItem> items = new ArrayList<>();

    public void submitList(List<CorrectionItem> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public CorrectionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_correction, parent, false);
        return new CorrectionViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CorrectionViewHolder holder, int position) {
        CorrectionItem item = items.get(position);
        Context context = holder.itemView.getContext();

        holder.tvStatement.setText(item.getStatement());
        holder.tvCorrectAnswer.setText(item.getCorrectAnswer());
        holder.tvExplanation.setText(item.getExplanation());

        if (item.isCorrect()) {
            holder.tvResultStatus.setText(R.string.correction_status_correct);
            holder.tvResultStatus.setBackgroundResource(R.drawable.bg_success_badge);
            holder.tvResultStatus.setTextColor(ContextCompat.getColor(context, R.color.quiz_success_dark));
        } else {
            holder.tvResultStatus.setText(R.string.correction_status_incorrect);
            holder.tvResultStatus.setBackgroundResource(R.drawable.bg_error_box);
            holder.tvResultStatus.setTextColor(ContextCompat.getColor(context, R.color.quiz_error_dark));
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    public static class CorrectionViewHolder extends RecyclerView.ViewHolder {

        final TextView tvResultStatus;
        final TextView tvStatement;
        final TextView tvCorrectAnswer;
        final TextView tvExplanation;

        CorrectionViewHolder(@NonNull View itemView) {
            super(itemView);
            tvResultStatus = itemView.findViewById(R.id.tv_result_status);
            tvStatement = itemView.findViewById(R.id.tv_statement);
            tvCorrectAnswer = itemView.findViewById(R.id.tv_correct_answer);
            tvExplanation = itemView.findViewById(R.id.tv_explanation);
        }
    }
}
