package com.example.quizmaster;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.quizmaster.adapter.CourseAdapter;
import com.example.quizmaster.model.CourseItem;
import com.example.quizmaster.util.EdgeToEdgeHelper;
import com.example.quizmaster.util.UiMockDataProvider;

import java.util.List;

/**
 * Écran de liste des cours importés (ESS-04).
 * Affiche un RecyclerView, l'état vide, le chargement et les erreurs éventuelles.
 */
public class CourseListActivity extends AppCompatActivity {

    private RecyclerView rvCourses;
    private ProgressBar pbLoading;
    private TextView tvEmptyState;
    private TextView tvErrorMessage;
    private CourseAdapter courseAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdgeHelper.apply(this);
        setContentView(R.layout.activity_course_list);

        rvCourses = findViewById(R.id.rv_courses);
        pbLoading = findViewById(R.id.pb_loading);
        tvEmptyState = findViewById(R.id.tv_empty_state);
        tvErrorMessage = findViewById(R.id.tv_error_message);

        courseAdapter = new CourseAdapter(this::onGenerateQuizClicked);
        rvCourses.setLayoutManager(new LinearLayoutManager(this));
        rvCourses.setAdapter(courseAdapter);

        loadCourses();
    }

    private void loadCourses() {
        pbLoading.setVisibility(View.VISIBLE);
        tvErrorMessage.setVisibility(View.GONE);
        tvEmptyState.setVisibility(View.GONE);

        // TODO(API): Remplacer par l'appel GET /courses (Retrofit).
        List<CourseItem> courses = UiMockDataProvider.getCourses();
        pbLoading.setVisibility(View.GONE);

        if (courses.isEmpty()) {
            rvCourses.setVisibility(View.GONE);
            tvEmptyState.setVisibility(View.VISIBLE);
        } else {
            rvCourses.setVisibility(View.VISIBLE);
            tvEmptyState.setVisibility(View.GONE);
            courseAdapter.submitList(courses);
        }
    }

    private void onGenerateQuizClicked(CourseItem course) {
        Intent intent = new Intent(this, QuizLoadingActivity.class);
        intent.putExtra(QuizLoadingActivity.EXTRA_COURSE_ID, course.getId());
        intent.putExtra(QuizLoadingActivity.EXTRA_COURSE_TITLE, course.getTitle());
        startActivity(intent);
    }
}
