package cm.supptic.quizmaster.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import java.util.ArrayList;
import java.util.List;
import cm.supptic.quizmaster.R;
import cm.supptic.quizmaster.model.Models;
import cm.supptic.quizmaster.network.ApiClient;
import cm.supptic.quizmaster.util.ApiCallback;

/** Passage du quiz : 5 questions, choix A à D, puis soumission au serveur. */
public class QuizActivity extends AppCompatActivity {
    public static final String EXTRA_QUIZ_ID = "quiz_id";
    public static final String EXTRA_SOURCE = "source";
    public static final String EXTRA_QUESTION_IDS = "question_ids";
    public static final String EXTRA_STATEMENTS = "statements";
    // 4 entrées par question, format « LABEL|contenu ».
    public static final String EXTRA_OPTIONS = "options";

    private List<String> questionIds;
    private List<String> statements;
    private List<String> flatOptions;
    private final String[] chosen = new String[5];
    private int current = 0;

    private TextView counter;
    private TextView statementView;
    private RadioGroup optionsGroup;
    private TextView errorText;
    private Button nextButton;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_quiz);
        questionIds = getIntent().getStringArrayListExtra(EXTRA_QUESTION_IDS);
        statements = getIntent().getStringArrayListExtra(EXTRA_STATEMENTS);
        flatOptions = getIntent().getStringArrayListExtra(EXTRA_OPTIONS);
        if (questionIds == null || statements == null || flatOptions == null
                || questionIds.isEmpty()) {
            Toast.makeText(this, "Quiz invalide : retour à l'accueil", Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        counter = findViewById(R.id.counter);
        statementView = findViewById(R.id.statement);
        optionsGroup = findViewById(R.id.options);
        errorText = findViewById(R.id.error_text);
        nextButton = findViewById(R.id.next);
        // Source discrète : on informe sans alarmer (le repli est un quiz complet).
        if ("fallback".equals(getIntent().getStringExtra(EXTRA_SOURCE))) {
            findViewById(R.id.source_notice).setVisibility(View.VISIBLE);
        }
        nextButton.setOnClickListener(v -> onNext());
        display(0);
    }

    private void display(int index) {
        current = index;
        counter.setText("Question " + (index + 1) + " sur " + questionIds.size());
        android.widget.ProgressBar progress = findViewById(R.id.progress_quiz);
        progress.setMax(questionIds.size());
        progress.setProgress(index + 1);
        statementView.setText(statements.get(index));
        optionsGroup.removeAllViews();
        for (int i = 0; i < 4; i++) {
            String entry = flatOptions.get(index * 4 + i);
            RadioButton radio = new RadioButton(this);
            radio.setText(entry.substring(0, 1) + ". " + entry.substring(2));
            radio.setTag(entry.substring(0, 1));
            radio.setTextSize(16f);
            radio.setPadding(24, 24, 24, 24);
            radio.setMinHeight(96);
            radio.setBackgroundResource(R.drawable.bg_option_selector);
            android.widget.LinearLayout.LayoutParams params =
                    new android.widget.LinearLayout.LayoutParams(
                            android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                            android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
            params.setMargins(0, 0, 0, 16);
            radio.setLayoutParams(params);
            optionsGroup.addView(radio);
        }
        if (chosen[index] != null) {
            for (int i = 0; i < optionsGroup.getChildCount(); i++) {
                RadioButton radio = (RadioButton) optionsGroup.getChildAt(i);
                if (chosen[index].equals(radio.getTag())) radio.setChecked(true);
            }
        }
        nextButton.setText(index == questionIds.size() - 1 ? "Valider et voir le résultat" : "Suivant");
    }

    private void onNext() {
        int selectedId = optionsGroup.getCheckedRadioButtonId();
        if (selectedId == -1) {
            errorText.setText("Choisissez une proposition avant de continuer.");
            errorText.setVisibility(View.VISIBLE);
            return;
        }
        errorText.setVisibility(View.GONE);
        RadioButton selected = findViewById(selectedId);
        chosen[current] = String.valueOf(selected.getTag());
        if (current < questionIds.size() - 1) {
            display(current + 1);
        } else {
            // Confirmation avant soumission définitive (un seul envoi accepté ensuite).
            new android.app.AlertDialog.Builder(this)
                    .setTitle("Valider le quiz ?")
                    .setMessage("Vos réponses seront transmises et corrigées. "
                            + "Vous ne pourrez plus les modifier.")
                    .setPositiveButton("Valider", (d, w) -> submit())
                    .setNegativeButton("Revoir mes réponses", (d, w) -> d.dismiss())
                    .show();
        }
    }

    private void submit() {
        nextButton.setEnabled(false);
        List<Models.Answer> answers = new ArrayList<>();
        for (int i = 0; i < questionIds.size(); i++) {
            answers.add(new Models.Answer(questionIds.get(i), chosen[i]));
        }
        String quizId = getIntent().getStringExtra(EXTRA_QUIZ_ID);
        // En cas d'échec réseau : message clair et bouton de réessai,
        // aucune perte des réponses déjà saisies.
        ApiClient.get(this).submit(quizId, new Models.SubmitRequest(answers))
                .enqueue(new ApiCallback<Models.Result>(this) {
            @Override public void onDone() { nextButton.setEnabled(true); }
            @Override public void onSuccess(Models.Result result) { openResults(result); }
            @Override public void onFailure(retrofit2.Call<Models.Result> call, Throwable t) {
                Toast.makeText(QuizActivity.this,
                        "Envoi impossible. Vérifiez le réseau, puis réessayez : vos réponses sont conservées.",
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    private void openResults(Models.Result result) {
        StringBuilder text = new StringBuilder();
        for (Models.Correction correction : result.corrections) {
            text.append(correction.is_correct ? "✔ Bonne réponse" : "✘ Mauvaise réponse");
            text.append(" — bonne réponse : ").append(correction.correct_label).append('\n');
            text.append(correction.explanation).append('\n');
            if (!correction.is_correct && correction.advice != null && !correction.advice.isEmpty()) {
                text.append("Conseil : ").append(correction.advice).append('\n');
            }
            text.append('\n');
        }
        Intent intent = new Intent(this, ResultsActivity.class);
        intent.putExtra(ResultsActivity.EXTRA_SCORE, result.score);
        intent.putExtra(ResultsActivity.EXTRA_TOTAL, result.total);
        intent.putExtra(ResultsActivity.EXTRA_PERCENTAGE, result.percentage);
        intent.putExtra(ResultsActivity.EXTRA_CORRECTIONS, text.toString());
        startActivity(intent);
        finish();
    }
}
