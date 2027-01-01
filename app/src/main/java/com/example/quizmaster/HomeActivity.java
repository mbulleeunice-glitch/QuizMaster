package com.example.quizmaster;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.quizmaster.util.EdgeToEdgeHelper;
import com.example.quizmaster.util.SessionManager;
import com.example.quizmaster.util.UiMockDataProvider;

import java.util.Locale;

/**
 * Écran d'accueil principal (ESS-04).
 * Affiche le message de bienvenue, un résumé rapide et les 4 actions principales + profil.
 */
public class HomeActivity extends AppCompatActivity {

    private TextView tvWelcomeUser;
    private TextView tvSummaryQuizzesCount;
    private TextView tvSummaryAverageScore;
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdgeHelper.apply(this);
        setContentView(R.layout.activity_home);

        sessionManager = new SessionManager(this);

        tvWelcomeUser = findViewById(R.id.tv_welcome_user);
        tvSummaryQuizzesCount = findViewById(R.id.tv_summary_quizzes_count);
        tvSummaryAverageScore = findViewById(R.id.tv_summary_average_score);

        Button btnProfile = findViewById(R.id.btn_profile);
        Button btnImportCourse = findViewById(R.id.btn_import_course);
        Button btnViewCourses = findViewById(R.id.btn_view_courses);
        Button btnViewHistory = findViewById(R.id.btn_view_history);
        Button btnViewStatistics = findViewById(R.id.btn_view_statistics);

        btnProfile.setOnClickListener(v ->
                startActivity(new Intent(this, ProfileActivity.class))
        );
        btnImportCourse.setOnClickListener(v ->
                startActivity(new Intent(this, ImportCourseActivity.class))
        );
        btnViewCourses.setOnClickListener(v ->
                startActivity(new Intent(this, CourseListActivity.class))
        );
        btnViewHistory.setOnClickListener(v ->
                startActivity(new Intent(this, HistoryActivity.class))
        );
        btnViewStatistics.setOnClickListener(v ->
                startActivity(new Intent(this, StatisticsActivity.class))
        );
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshHeaderAndSummary();
    }

    private void refreshHeaderAndSummary() {
        String fullName = sessionManager.getFullName();
        tvWelcomeUser.setText(getString(R.string.home_welcome_format, fullName));

        // TODO(API): Charger le résumé rapide depuis GET /statistics si disponible.
        int totalAttempts = UiMockDataProvider.getTotalAttempts();
        tvSummaryQuizzesCount.setText(String.valueOf(totalAttempts));

        if (totalAttempts > 0) {
            int average = UiMockDataProvider.getAveragePercentage();
            tvSummaryAverageScore.setText(String.format(Locale.FRANCE, "%d %%", average));
        } else {
            tvSummaryAverageScore.setText(R.string.home_summary_default_average);
        }
    }
}
