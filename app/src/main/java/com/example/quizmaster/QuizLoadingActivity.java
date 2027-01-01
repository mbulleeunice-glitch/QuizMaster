package com.example.quizmaster;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.quizmaster.util.EdgeToEdgeHelper;

/**
 * Écran d'attente pendant la génération du quiz par l'IA (jusqu'à 30 secondes).
 * Gère les états chargement, erreur avec réessai, et annulation.
 */
public class QuizLoadingActivity extends AppCompatActivity {

    public static final String EXTRA_COURSE_ID = "extra_course_id";
    public static final String EXTRA_COURSE_TITLE = "extra_course_title";

    private ProgressBar pbGenerating;
    private TextView tvLoadingTitle;
    private TextView tvLoadingSubtitle;
    private TextView tvErrorMessage;
    private Button btnRetry;

    private String courseId;
    private String courseTitle;
    private final Handler handler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdgeHelper.apply(this);
        setContentView(R.layout.activity_quiz_loading);

        courseId = getIntent().getStringExtra(EXTRA_COURSE_ID);
        courseTitle = getIntent().getStringExtra(EXTRA_COURSE_TITLE);
        if (courseTitle == null || courseTitle.trim().isEmpty()) {
            courseTitle = getString(R.string.course_sample_title);
        }

        pbGenerating = findViewById(R.id.pb_generating);
        tvLoadingTitle = findViewById(R.id.tv_loading_title);
        tvLoadingSubtitle = findViewById(R.id.tv_loading_subtitle);
        tvErrorMessage = findViewById(R.id.tv_error_message);
        btnRetry = findViewById(R.id.btn_retry);
        Button btnCancel = findViewById(R.id.btn_cancel);

        btnRetry.setOnClickListener(v -> startQuizGeneration());
        btnCancel.setOnClickListener(v -> finish());

        startQuizGeneration();
    }

    private void startQuizGeneration() {
        pbGenerating.setVisibility(View.VISIBLE);
        tvLoadingTitle.setText(R.string.quiz_loading_title);
        tvLoadingSubtitle.setVisibility(View.VISIBLE);
        tvErrorMessage.setVisibility(View.GONE);
        btnRetry.setVisibility(View.GONE);

        // TODO(API): Remplacer par l'appel POST /courses/{courseId}/generate-quiz (Retrofit).
        // En cas d'échec réseau/timeout, appeler showGenerationError(getString(R.string.error_network)).
        handler.postDelayed(() -> {
            Intent intent = new Intent(this, QuizActivity.class);
            intent.putExtra(QuizActivity.EXTRA_COURSE_ID, courseId);
            intent.putExtra(QuizActivity.EXTRA_COURSE_TITLE, courseTitle);
            intent.putExtra(QuizActivity.EXTRA_IS_FALLBACK, false);
            startActivity(intent);
            finish();
        }, 1200L);
    }

    /**
     * Affiche l'état d'erreur avec le bouton Réessayer si la génération échoue.
     */
    public void showGenerationError(String message) {
        pbGenerating.setVisibility(View.GONE);
        tvLoadingSubtitle.setVisibility(View.GONE);
        tvErrorMessage.setText(message);
        tvErrorMessage.setVisibility(View.VISIBLE);
        btnRetry.setVisibility(View.VISIBLE);
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
