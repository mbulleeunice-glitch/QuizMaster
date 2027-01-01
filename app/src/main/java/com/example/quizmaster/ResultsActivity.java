package com.example.quizmaster;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.quizmaster.adapter.CorrectionAdapter;
import com.example.quizmaster.model.CorrectionItem;
import com.example.quizmaster.util.EdgeToEdgeHelper;
import com.example.quizmaster.util.UiMockDataProvider;

import java.util.List;
import java.util.Locale;

/**
 * Écran des résultats et de la correction détaillée (ESS-05).
 * Affiche le score, le pourcentage, le message de feedback et les 5 corrections.
 */
public class ResultsActivity extends AppCompatActivity {

    public static final String EXTRA_SCORE = "extra_score";
    public static final String EXTRA_TOTAL = "extra_total";
    public static final String EXTRA_PERCENTAGE = "extra_percentage";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdgeHelper.apply(this);
        setContentView(R.layout.activity_results);

        TextView tvScore = findViewById(R.id.tv_score);
        TextView tvPercentage = findViewById(R.id.tv_percentage);
        TextView tvFeedbackMessage = findViewById(R.id.tv_feedback_message);
        RecyclerView rvCorrections = findViewById(R.id.rv_corrections);
        Button btnGoHome = findViewById(R.id.btn_go_home);
        Button btnViewHistory = findViewById(R.id.btn_view_history);

        int score = getIntent().getIntExtra(EXTRA_SCORE, 0);
        int total = getIntent().getIntExtra(EXTRA_TOTAL, 5);
        int percentage = getIntent().getIntExtra(EXTRA_PERCENTAGE, 0);

        tvScore.setText(String.format(Locale.FRANCE, "%d / %d", score, total));
        tvPercentage.setText(String.format(Locale.FRANCE, "%d %%", percentage));
        tvFeedbackMessage.setText(buildFeedbackMessage(percentage));

        CorrectionAdapter adapter = new CorrectionAdapter();
        rvCorrections.setLayoutManager(new LinearLayoutManager(this));
        rvCorrections.setAdapter(adapter);

        // TODO(API): Afficher la liste des corrections renvoyée par l'API de soumission.
        List<CorrectionItem> corrections = UiMockDataProvider.getLastCorrections();
        adapter.submitList(corrections);

        btnGoHome.setOnClickListener(v -> {
            Intent intent = new Intent(this, HomeActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            finish();
        });

        btnViewHistory.setOnClickListener(v -> {
            startActivity(new Intent(this, HistoryActivity.class));
            finish();
        });
    }

    private String buildFeedbackMessage(int percentage) {
        if (percentage >= 80) {
            return "Excellent travail ! Tu maîtrises très bien ce cours.";
        }
        if (percentage >= 60) {
            return "Bon résultat ! Encore quelques révisions pour viser la perfection.";
        }
        return "Continue tes efforts ! Relis les corrections ci-dessous pour progresser.";
    }
}
