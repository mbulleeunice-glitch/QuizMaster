package com.example.quizmaster;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.quizmaster.model.CorrectionItem;
import com.example.quizmaster.model.QuizQuestion;
import com.example.quizmaster.util.EdgeToEdgeHelper;
import com.example.quizmaster.util.UiMockDataProvider;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Interface de questions QCM (ESS-05).
 * Gère le bandeau fallback, la progression (1/5 à 5/5), les 4 RadioButtons,
 * la validation de sélection et la soumission finale vers ResultsActivity.
 */
public class QuizActivity extends AppCompatActivity {

    public static final String EXTRA_COURSE_ID = "extra_course_id";
    public static final String EXTRA_COURSE_TITLE = "extra_course_title";
    public static final String EXTRA_IS_FALLBACK = "extra_is_fallback";

    private TextView tvQuestionCounter;
    private ProgressBar pbQuizProgress;
    private TextView tvQuestionStatement;
    private RadioGroup rgOptions;
    private RadioButton rbOptionA;
    private RadioButton rbOptionB;
    private RadioButton rbOptionC;
    private RadioButton rbOptionD;
    private TextView tvErrorMessage;
    private Button btnNextQuestion;
    private ProgressBar pbSubmitting;

    private String courseTitle;
    private List<QuizQuestion> questions;
    private int[] selectedAnswers;
    private int currentIndex = 0;

    private final Handler handler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdgeHelper.apply(this);
        setContentView(R.layout.activity_quiz);

        courseTitle = getIntent().getStringExtra(EXTRA_COURSE_TITLE);
        if (courseTitle == null || courseTitle.trim().isEmpty()) {
            courseTitle = getString(R.string.course_sample_title);
        }
        boolean isFallback = getIntent().getBooleanExtra(EXTRA_IS_FALLBACK, false);

        TextView tvFallbackNotice = findViewById(R.id.tv_fallback_notice);
        tvQuestionCounter = findViewById(R.id.tv_question_counter);
        pbQuizProgress = findViewById(R.id.pb_quiz_progress);
        tvQuestionStatement = findViewById(R.id.tv_question_statement);
        rgOptions = findViewById(R.id.rg_options);
        rbOptionA = findViewById(R.id.rb_option_a);
        rbOptionB = findViewById(R.id.rb_option_b);
        rbOptionC = findViewById(R.id.rb_option_c);
        rbOptionD = findViewById(R.id.rb_option_d);
        tvErrorMessage = findViewById(R.id.tv_error_message);
        btnNextQuestion = findViewById(R.id.btn_next_question);
        pbSubmitting = findViewById(R.id.pb_submitting);

        tvFallbackNotice.setVisibility(isFallback ? View.VISIBLE : View.GONE);

        // TODO(API): Recevoir les 5 questions générées par le backend.
        questions = UiMockDataProvider.getSampleQuestionsForCourse(courseTitle);
        selectedAnswers = new int[questions.size()];
        Arrays.fill(selectedAnswers, -1);

        pbQuizProgress.setMax(questions.size());

        rgOptions.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId != -1) {
                hideError();
            }
        });

        btnNextQuestion.setOnClickListener(v -> onNextOrSubmitClicked());

        displayQuestion(currentIndex);
    }

    private void displayQuestion(int index) {
        QuizQuestion question = questions.get(index);
        int total = questions.size();
        int humanIndex = index + 1;

        tvQuestionCounter.setText(getString(R.string.quiz_question_counter_format, humanIndex, total));
        pbQuizProgress.setProgress(humanIndex);
        tvQuestionStatement.setText(question.getStatement());

        rgOptions.clearCheck();
        rbOptionA.setText(question.getOptionA());
        rbOptionB.setText(question.getOptionB());
        rbOptionC.setText(question.getOptionC());
        rbOptionD.setText(question.getOptionD());

        hideError();

        if (index == total - 1) {
            btnNextQuestion.setText(R.string.quiz_btn_submit);
        } else {
            btnNextQuestion.setText(R.string.quiz_btn_next);
        }
    }

    private void onNextOrSubmitClicked() {
        int selectedIndex = getSelectedOptionIndex();
        if (selectedIndex == -1) {
            showError(getString(R.string.quiz_error_no_selection));
            return;
        }

        selectedAnswers[currentIndex] = selectedIndex;

        if (currentIndex < questions.size() - 1) {
            currentIndex++;
            displayQuestion(currentIndex);
        } else {
            submitQuiz();
        }
    }

    private int getSelectedOptionIndex() {
        int checkedId = rgOptions.getCheckedRadioButtonId();
        if (checkedId == R.id.rb_option_a) {
            return 0;
        }
        if (checkedId == R.id.rb_option_b) {
            return 1;
        }
        if (checkedId == R.id.rb_option_c) {
            return 2;
        }
        if (checkedId == R.id.rb_option_d) {
            return 3;
        }
        return -1;
    }

    private void submitQuiz() {
        pbSubmitting.setVisibility(View.VISIBLE);
        btnNextQuestion.setEnabled(false);

        // TODO(API): Remplacer le calcul local par POST /quizzes/{quizId}/submit (Retrofit).
        handler.postDelayed(() -> {
            int score = 0;
            List<CorrectionItem> corrections = new ArrayList<>();

            for (int i = 0; i < questions.size(); i++) {
                QuizQuestion q = questions.get(i);
                boolean isCorrect = selectedAnswers[i] == q.getCorrectIndex();
                if (isCorrect) {
                    score++;
                }
                corrections.add(new CorrectionItem(
                        q.getStatement(),
                        isCorrect,
                        q.getOptionByIndex(q.getCorrectIndex()),
                        q.getExplanation()
                ));
            }

            int total = questions.size();
            int percentage = total > 0 ? Math.round((score * 100f) / total) : 0;
            UiMockDataProvider.saveQuizAttempt(courseTitle, percentage, corrections);

            pbSubmitting.setVisibility(View.GONE);

            Intent intent = new Intent(this, ResultsActivity.class);
            intent.putExtra(ResultsActivity.EXTRA_SCORE, score);
            intent.putExtra(ResultsActivity.EXTRA_TOTAL, total);
            intent.putExtra(ResultsActivity.EXTRA_PERCENTAGE, percentage);
            startActivity(intent);
            finish();
        }, 600L);
    }

    private void showError(String message) {
        tvErrorMessage.setText(message);
        tvErrorMessage.setVisibility(View.VISIBLE);
    }

    private void hideError() {
        tvErrorMessage.setText("");
        tvErrorMessage.setVisibility(View.GONE);
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
