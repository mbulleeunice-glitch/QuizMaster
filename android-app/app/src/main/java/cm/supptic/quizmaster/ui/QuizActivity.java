package cm.supptic.quizmaster.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import java.util.ArrayList;
import java.util.List;
import cm.supptic.quizmaster.R;
import cm.supptic.quizmaster.model.Models;
import cm.supptic.quizmaster.network.ApiClient;
import cm.supptic.quizmaster.util.ApiCallback;
import cm.supptic.quizmaster.util.CorrectionFormatter;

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
    private static final String STATE_CHOSEN = "chosen";
    private static final String STATE_CURRENT = "current";

    private String[] chosen;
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
        chosen = new String[questionIds.size()];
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
        // Retour : question précédente, puis confirmation avant d'abandonner.
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override public void handleOnBackPressed() {
                rememberChoice();
                if (current > 0) display(current - 1); else confirmLeave();
            }
        });
        int start = 0;
        if (state != null) {   // rotation ou retour après mise en arrière-plan
            String[] saved = state.getStringArray(STATE_CHOSEN);
            if (saved != null && saved.length == chosen.length) chosen = saved;
            start = Math.min(state.getInt(STATE_CURRENT, 0), chosen.length - 1);
        }
        display(start);
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        if (chosen == null) return;
        rememberChoice();
        state.putStringArray(STATE_CHOSEN, chosen);
        state.putInt(STATE_CURRENT, current);
    }

    private void rememberChoice() {
        View selected = optionsGroup.findViewById(optionsGroup.getCheckedRadioButtonId());
        if (selected != null) chosen[current] = String.valueOf(selected.getTag());
    }

    private void confirmLeave() {
        new android.app.AlertDialog.Builder(this)
                .setTitle("Quitter le quiz ?")
                .setMessage("Vos réponses ne seront pas enregistrées.")
                .setPositiveButton("Quitter", (d, w) -> finish())
                .setNegativeButton("Continuer le quiz", (d, w) -> d.dismiss())
                .show();
    }

    private void display(int index) {
        current = index;
        counter.setText("Question " + (index + 1) + " sur " + questionIds.size());
        android.widget.ProgressBar progress = findViewById(R.id.progress_quiz);
        progress.setMax(questionIds.size());
        progress.setProgress(index + 1);
        statementView.setText(statements.get(index));
        errorText.setVisibility(View.GONE);
        // Sans clearCheck, RadioGroup garde l'identifiant de la question
        // précédente : valider sans choisir ferait planter l'application.
        optionsGroup.clearCheck();
        optionsGroup.removeAllViews();
        for (int i = 0; i < 4; i++) {
            String entry = flatOptions.get(index * 4 + i);
            RadioButton radio = new RadioButton(this);
            radio.setText(entry.substring(0, 1) + ". " + entry.substring(2));
            radio.setTag(entry.substring(0, 1));
            radio.setSaveEnabled(false);   // l'état est conservé dans « chosen »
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
        rememberChoice();
        if (chosen[current] == null) {
            errorText.setText("Choisissez une proposition avant de continuer.");
            errorText.setVisibility(View.VISIBLE);
            return;
        }
        errorText.setVisibility(View.GONE);
        if (current < questionIds.size() - 1) {
            display(current + 1);
        } else {
            // Confirmation avant soumission définitive (un seul envoi accepté ensuite).
            new android.app.AlertDialog.Builder(this)
                    .setTitle("Valider le quiz ?")
                    .setMessage("Vos réponses seront transmises et corrigées. "
                            + "Vous ne pourrez plus les modifier.")
                    .setPositiveButton("Valider", (d, w) -> submit())
                    .setNegativeButton("Revoir mes réponses", (d, w) -> display(0))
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
            @Override public void onResponse(retrofit2.Call<Models.Result> call,
                                             retrofit2.Response<Models.Result> response) {
                if (response.code() == 409) {
                    // Envoi précédent reçu mais réponse perdue : le score est enregistré.
                    Toast.makeText(QuizActivity.this,
                            "Ce quiz est déjà enregistré : retrouvez votre score dans l'historique.",
                            Toast.LENGTH_LONG).show();
                    startActivity(new Intent(QuizActivity.this, StatisticsActivity.class));
                    finish();
                    return;
                }
                super.onResponse(call, response);
            }
            @Override public void onFailure(retrofit2.Call<Models.Result> call, Throwable t) {
                onDone();   // réactive le bouton pour permettre le réessai
                Toast.makeText(QuizActivity.this,
                        "Envoi impossible. Vérifiez le réseau, puis réessayez : vos réponses sont conservées.",
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    private void openResults(Models.Result result) {
        String corrections = CorrectionFormatter.format(
                result.corrections, questionIds, statements, flatOptions, chosen);
        Intent intent = new Intent(this, ResultsActivity.class);
        intent.putExtra(ResultsActivity.EXTRA_SCORE, result.score);
        intent.putExtra(ResultsActivity.EXTRA_TOTAL, result.total);
        intent.putExtra(ResultsActivity.EXTRA_PERCENTAGE, result.percentage);
        intent.putExtra(ResultsActivity.EXTRA_CORRECTIONS, corrections);
        startActivity(intent);
        finish();
    }
}
