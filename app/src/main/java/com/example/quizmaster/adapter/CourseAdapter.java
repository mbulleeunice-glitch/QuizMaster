package com.example.quizmaster.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.quizmaster.R;
import com.example.quizmaster.model.CourseItem;

import java.util.ArrayList;
import java.util.List;

/**
 * Adapter RecyclerView pour la liste des cours (item_course.xml).
 */
public class CourseAdapter extends RecyclerView.Adapter<CourseAdapter.CourseViewHolder> {

    public interface OnGenerateQuizClickListener {
        void onGenerateQuizClick(CourseItem course);
    }

    private final List<CourseItem> courses = new ArrayList<>();
    private final OnGenerateQuizClickListener listener;

    public CourseAdapter(OnGenerateQuizClickListener listener) {
        this.listener = listener;
    }

    public void submitList(List<CourseItem> newCourses) {
        courses.clear();
        if (newCourses != null) {
            courses.addAll(newCourses);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public CourseViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_course, parent, false);
        return new CourseViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CourseViewHolder holder, int position) {
        CourseItem course = courses.get(position);
        holder.tvCourseTitle.setText(course.getTitle());
        holder.tvFileType.setText(course.getFileType());
        holder.tvCreatedAt.setText(course.getCreatedAt());
        holder.btnGenerateQuiz.setOnClickListener(v -> {
            if (listener != null) {
                listener.onGenerateQuizClick(course);
            }
        });
    }

    @Override
    public int getItemCount() {
        return courses.size();
    }

    public static class CourseViewHolder extends RecyclerView.ViewHolder {

        final TextView tvCourseTitle;
        final TextView tvFileType;
        final TextView tvCreatedAt;
        final Button btnGenerateQuiz;

        CourseViewHolder(@NonNull View itemView) {
            super(itemView);
            tvCourseTitle = itemView.findViewById(R.id.tv_course_title);
            tvFileType = itemView.findViewById(R.id.tv_file_type);
            tvCreatedAt = itemView.findViewById(R.id.tv_created_at);
            btnGenerateQuiz = itemView.findViewById(R.id.btn_generate_quiz);
        }
    }
}
